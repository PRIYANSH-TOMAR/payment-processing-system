package com.priyansh.payment.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentEventProducer {

    private final KafkaTemplate<String, PaymentEvent> kafkaTemplate;

    @Value("${kafka.topics.payment-events}")
    private String paymentEventsTopic;

    @Value("${kafka.topics.notification-events}")
    private String notificationEventsTopic;

    public void publishPaymentEvent(PaymentEvent event) {
        CompletableFuture<SendResult<String, PaymentEvent>> future =
            kafkaTemplate.send(paymentEventsTopic, event.getIdempotencyKey(), event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish payment event [{}]: {}", event.getEventType(), ex.getMessage());
            } else {
                log.info("Payment event published [{}] to partition [{}] offset [{}]",
                    event.getEventType(),
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset());
            }
        });
    }

    public void publishNotificationEvent(PaymentEvent event) {
        kafkaTemplate.send(notificationEventsTopic, event.getSenderEmail(), event);
    }
}
