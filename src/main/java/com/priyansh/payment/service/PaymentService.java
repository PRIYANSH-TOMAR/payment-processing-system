package com.priyansh.payment.service;

import com.priyansh.payment.dto.PaymentDTOs.*;
import com.priyansh.payment.entity.Transaction;
import com.priyansh.payment.entity.Wallet;
import com.priyansh.payment.exception.PaymentException;
import com.priyansh.payment.kafka.PaymentEvent;
import com.priyansh.payment.kafka.PaymentEventProducer;
import com.priyansh.payment.repository.TransactionRepository;
import com.priyansh.payment.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final FraudCheckService fraudCheckService;
    private final PaymentEventProducer eventProducer;

    @Transactional
    @CacheEvict(value = "walletBalance", allEntries = true)
    public TransactionResponse processPayment(String senderEmail, PaymentRequest request) {

        // Step 1: Idempotency check — prevent duplicate payments
        Optional<Transaction> existing = transactionRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existing.isPresent()) {
            log.info("Duplicate payment request detected. Key: {}", request.getIdempotencyKey());
            return mapToResponse(existing.get());
        }

        // Step 2: Load wallets
        Wallet senderWallet = walletRepository.findByUserEmail(senderEmail)
            .orElseThrow(() -> new PaymentException("Sender wallet not found"));
        Wallet receiverWallet = walletRepository.findByUserEmail(request.getReceiverEmail())
            .orElseThrow(() -> new PaymentException("Receiver wallet not found"));

        // Step 3: Fraud check
        FraudCheckService.FraudCheckResult fraudResult =
            fraudCheckService.check(senderWallet, receiverWallet, request.getAmount());

        if (!fraudResult.passed()) {
            Transaction blockedTxn = saveTransaction(request, senderWallet, receiverWallet,
                Transaction.TransactionStatus.FRAUD_BLOCKED, fraudResult.reason());
            eventProducer.publishPaymentEvent(buildEvent("FRAUD_BLOCKED", blockedTxn, senderEmail, request.getReceiverEmail()));
            throw new PaymentException("Transaction blocked: " + fraudResult.reason());
        }

        // Step 4: Balance check
        if (senderWallet.getBalance().compareTo(request.getAmount()) < 0) {
            throw new PaymentException("Insufficient wallet balance");
        }

        // Step 5: Debit sender, credit receiver (atomic with @Transactional)
        senderWallet.setBalance(senderWallet.getBalance().subtract(request.getAmount()));
        receiverWallet.setBalance(receiverWallet.getBalance().add(request.getAmount()));
        walletRepository.save(senderWallet);
        walletRepository.save(receiverWallet);

        // Step 6: Save transaction record
        Transaction txn = saveTransaction(request, senderWallet, receiverWallet,
            Transaction.TransactionStatus.SUCCESS, null);
        txn.setProcessedAt(LocalDateTime.now());
        transactionRepository.save(txn);

        // Step 7: Publish event to Kafka
        PaymentEvent event = buildEvent("PAYMENT_SUCCESS", txn, senderEmail, request.getReceiverEmail());
        eventProducer.publishPaymentEvent(event);
        eventProducer.publishNotificationEvent(event);

        log.info("Payment processed successfully. TxnID: {} Amount: ₹{}", txn.getId(), request.getAmount());
        return mapToResponse(txn);
    }

    @Transactional
    @CacheEvict(value = "walletBalance", key = "#userEmail")
    public WalletResponse creditWallet(String userEmail, BigDecimal amount) {
        Wallet wallet = walletRepository.findByUserEmail(userEmail)
            .orElseThrow(() -> new PaymentException("Wallet not found"));
        wallet.setBalance(wallet.getBalance().add(amount));
        walletRepository.save(wallet);
        log.info("Wallet credited. User: {} Amount: ₹{}", userEmail, amount);
        return mapWalletToResponse(wallet);
    }

    @Cacheable(value = "walletBalance", key = "#userEmail")
    public WalletResponse getWalletBalance(String userEmail) {
        Wallet wallet = walletRepository.findByUserEmail(userEmail)
            .orElseThrow(() -> new PaymentException("Wallet not found"));
        return mapWalletToResponse(wallet);
    }

    public Page<TransactionResponse> getTransactionHistory(String userEmail, Pageable pageable) {
        Wallet wallet = walletRepository.findByUserEmail(userEmail)
            .orElseThrow(() -> new PaymentException("Wallet not found"));
        return transactionRepository.findByWalletId(wallet.getId(), pageable)
            .map(this::mapToResponse);
    }

    private Transaction saveTransaction(PaymentRequest request, Wallet sender, Wallet receiver,
                                        Transaction.TransactionStatus status, String failureReason) {
        Transaction txn = Transaction.builder()
            .idempotencyKey(request.getIdempotencyKey())
            .senderWallet(sender)
            .receiverWallet(receiver)
            .amount(request.getAmount())
            .description(request.getDescription())
            .status(status)
            .type(Transaction.TransactionType.TRANSFER)
            .failureReason(failureReason)
            .build();
        return transactionRepository.save(txn);
    }

    private PaymentEvent buildEvent(String type, Transaction txn, String senderEmail, String receiverEmail) {
        return PaymentEvent.builder()
            .eventType(type)
            .idempotencyKey(txn.getIdempotencyKey())
            .transactionId(txn.getId())
            .senderEmail(senderEmail)
            .receiverEmail(receiverEmail)
            .amount(txn.getAmount())
            .status(txn.getStatus().name())
            .description(txn.getDescription())
            .timestamp(LocalDateTime.now())
            .build();
    }

    private TransactionResponse mapToResponse(Transaction txn) {
        return TransactionResponse.builder()
            .transactionId(txn.getId())
            .idempotencyKey(txn.getIdempotencyKey())
            .senderEmail(txn.getSenderWallet().getUser().getEmail())
            .receiverEmail(txn.getReceiverWallet().getUser().getEmail())
            .amount(txn.getAmount())
            .description(txn.getDescription())
            .status(txn.getStatus())
            .type(txn.getType())
            .failureReason(txn.getFailureReason())
            .createdAt(txn.getCreatedAt())
            .processedAt(txn.getProcessedAt())
            .build();
    }

    private WalletResponse mapWalletToResponse(Wallet wallet) {
        return WalletResponse.builder()
            .walletId(wallet.getId())
            .ownerEmail(wallet.getUser().getEmail())
            .balance(wallet.getBalance())
            .dailySpent(wallet.getDailySpent())
            .createdAt(wallet.getCreatedAt())
            .build();
    }
}
