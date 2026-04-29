package com.priyansh.payment.dto;

import com.priyansh.payment.entity.Transaction;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaymentDTOs {

    @Data
    public static class PaymentRequest {
        @NotBlank(message = "Idempotency key is required")
        private String idempotencyKey;

        @NotBlank(message = "Receiver email is required")
        @Email
        private String receiverEmail;

        @NotNull
        @DecimalMin(value = "1.00", message = "Minimum transfer amount is ₹1")
        @DecimalMax(value = "100000.00", message = "Maximum transfer amount is ₹1,00,000")
        private BigDecimal amount;

        private String description;
    }

    @Data
    public static class WalletCreditRequest {
        @NotNull
        @DecimalMin(value = "1.00")
        private BigDecimal amount;
    }

    @Builder
    @Data
    public static class WalletResponse {
        private Long walletId;
        private String ownerEmail;
        private BigDecimal balance;
        private BigDecimal dailySpent;
        private LocalDateTime createdAt;
    }

    @Builder
    @Data
    public static class TransactionResponse {
        private Long transactionId;
        private String idempotencyKey;
        private String senderEmail;
        private String receiverEmail;
        private BigDecimal amount;
        private String description;
        private Transaction.TransactionStatus status;
        private Transaction.TransactionType type;
        private String failureReason;
        private LocalDateTime createdAt;
        private LocalDateTime processedAt;
    }
}
