package com.priyansh.payment.service;

import com.priyansh.payment.entity.Wallet;
import com.priyansh.payment.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Slf4j
public class FraudCheckService {

    private final TransactionRepository transactionRepository;

    @Value("${payment.fraud.max-single-transaction}")
    private BigDecimal maxSingleTransaction;

    @Value("${payment.fraud.max-daily-limit}")
    private BigDecimal maxDailyLimit;

    /**
     * Applies rule-based fraud detection logic:
     * Rule 1 - Single transaction limit
     * Rule 2 - Daily spending limit
     * Rule 3 - Self-transfer check
     */
    public FraudCheckResult check(Wallet senderWallet, Wallet receiverWallet, BigDecimal amount) {

        // Rule 1: Single transaction limit
        if (amount.compareTo(maxSingleTransaction) > 0) {
            log.warn("[FRAUD] Single transaction limit exceeded. User: {} Amount: {}",
                senderWallet.getUser().getEmail(), amount);
            return FraudCheckResult.blocked("Single transaction limit of ₹" + maxSingleTransaction + " exceeded");
        }

        // Rule 2: Daily spending limit
        BigDecimal spentToday = transactionRepository.sumSpentSince(
            senderWallet.getId(),
            LocalDate.now().atStartOfDay()
        );
        if (spentToday.add(amount).compareTo(maxDailyLimit) > 0) {
            log.warn("[FRAUD] Daily limit exceeded. User: {} Daily spent: {} + {}",
                senderWallet.getUser().getEmail(), spentToday, amount);
            return FraudCheckResult.blocked("Daily spending limit of ₹" + maxDailyLimit + " exceeded");
        }

        // Rule 3: Self-transfer not allowed
        if (senderWallet.getId().equals(receiverWallet.getId())) {
            return FraudCheckResult.blocked("Self-transfer is not permitted");
        }

        return FraudCheckResult.passed();
    }

    public record FraudCheckResult(boolean passed, String reason) {
        static FraudCheckResult passed() { return new FraudCheckResult(true, null); }
        static FraudCheckResult blocked(String reason) { return new FraudCheckResult(false, reason); }
    }
}
