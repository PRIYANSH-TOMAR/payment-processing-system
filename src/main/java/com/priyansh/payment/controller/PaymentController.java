package com.priyansh.payment.controller;

import com.priyansh.payment.dto.PaymentDTOs.*;
import com.priyansh.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Payments", description = "Wallet and payment transaction endpoints")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/transfer")
    @Operation(summary = "Transfer funds", description = "Transfer money between wallets with fraud detection and idempotency")
    public ResponseEntity<TransactionResponse> transfer(
            @AuthenticationPrincipal UserDetails user,
            @Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.ok(paymentService.processPayment(user.getUsername(), request));
    }

    @PostMapping("/wallet/credit")
    @Operation(summary = "Credit wallet", description = "Add funds to authenticated user's wallet")
    public ResponseEntity<WalletResponse> creditWallet(
            @AuthenticationPrincipal UserDetails user,
            @Valid @RequestBody WalletCreditRequest request) {
        return ResponseEntity.ok(paymentService.creditWallet(user.getUsername(), request.getAmount()));
    }

    @GetMapping("/wallet/balance")
    @Operation(summary = "Get wallet balance", description = "Fetches current balance (Redis-cached for performance)")
    public ResponseEntity<WalletResponse> getBalance(@AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(paymentService.getWalletBalance(user.getUsername()));
    }

    @GetMapping("/transactions")
    @Operation(summary = "Transaction history", description = "Paginated transaction history for authenticated user")
    public ResponseEntity<Page<TransactionResponse>> getHistory(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<TransactionResponse> history = paymentService.getTransactionHistory(
            user.getUsername(),
            PageRequest.of(page, size, Sort.by("createdAt").descending())
        );
        return ResponseEntity.ok(history);
    }

    @GetMapping("/admin/all-transactions")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "All transactions (Admin)", description = "Admin-only endpoint to view all transactions")
    public ResponseEntity<Page<TransactionResponse>> getAllTransactions(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(paymentService.getTransactionHistory(
            user.getUsername(),
            PageRequest.of(page, size, Sort.by("createdAt").descending())
        ));
    }
}
