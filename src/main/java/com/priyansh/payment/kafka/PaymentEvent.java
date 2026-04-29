package com.priyansh.payment.kafka;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentEvent {
    private String eventType;          // PAYMENT_SUCCESS, PAYMENT_FAILED, FRAUD_BLOCKED
    private String idempotencyKey;
    private Long transactionId;
    private String senderEmail;
    private String receiverEmail;
    private BigDecimal amount;
    private String status;
    private String description;
    private LocalDateTime timestamp;
}
