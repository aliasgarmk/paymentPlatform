package com.paymentplatform.notification.service;

import com.paymentplatform.common.dto.event.NotificationEvent;
import com.paymentplatform.common.util.KafkaTopics;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationProducerService {

    private static final Logger log = LoggerFactory.getLogger(NotificationProducerService.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendTransactionNotification(UUID userId, UUID transactionId, String type, Map<String, String> payload) {
        NotificationEvent event = NotificationEvent.builder()
                .eventId(UUID.randomUUID())
                .userId(userId)
                .type(type)
                .templateId(resolveTemplate(type))
                .channel("EMAIL")
                .payload(payload)
                .correlationId(UUID.randomUUID().toString())
                .timestamp(Instant.now())
                .build();

        kafkaTemplate.send(KafkaTopics.NOTIF_SEND, userId.toString(), event);
        log.info("Notification event published: userId={}, type={}, transactionId={}", userId, type, transactionId);
    }

    private String resolveTemplate(String type) {
        return switch (type) {
            case "DEBIT" -> "txn-debit-notification";
            case "CREDIT" -> "txn-credit-notification";
            case "TRANSFER_COMPLETE" -> "txn-transfer-complete";
            case "TRANSFER_FAILED" -> "txn-transfer-failed";
            case "FRAUD_ALERT" -> "fraud-alert-notification";
            default -> "generic-notification";
        };
    }
}
