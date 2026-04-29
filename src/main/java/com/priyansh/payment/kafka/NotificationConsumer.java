package com.priyansh.payment.kafka;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class NotificationConsumer {

    @KafkaListener(
        topics = "${kafka.topics.notification-events}",
        groupId = "notification-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleNotificationEvent(ConsumerRecord<String, PaymentEvent> record, Acknowledgment ack) {
        PaymentEvent event = record.value();
        try {
            log.info("Processing notification for event [{}] - User: {} Amount: {}",
                event.getEventType(), event.getSenderEmail(), event.getAmount());

            // Simulate notification dispatch (email/SMS/push)
            dispatchNotification(event);

            ack.acknowledge();
            log.info("Notification dispatched successfully for transaction [{}]", event.getTransactionId());
        } catch (Exception e) {
            log.error("Failed to process notification for event [{}]: {}", event.getEventType(), e.getMessage());
            // In production: push to DLQ (Dead Letter Queue)
        }
    }

    private void dispatchNotification(PaymentEvent event) {
        // Simulate notification logic based on event type
        switch (event.getEventType()) {
            case "PAYMENT_SUCCESS" ->
                log.info("[NOTIFY] ₹{} sent successfully to {} | TxnID: {}",
                    event.getAmount(), event.getReceiverEmail(), event.getTransactionId());
            case "PAYMENT_FAILED" ->
                log.info("[NOTIFY] Payment of ₹{} failed. Reason: {}", event.getAmount(), event.getStatus());
            case "FRAUD_BLOCKED" ->
                log.warn("[ALERT] Fraud attempt blocked for user {} | Amount: ₹{}",
                    event.getSenderEmail(), event.getAmount());
            default ->
                log.info("[NOTIFY] Event received: {}", event.getEventType());
        }
    }
}
