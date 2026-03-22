package com.paymentplatform.notification.kafka;

import com.paymentplatform.common.dto.event.NotificationEvent;
import com.paymentplatform.common.dto.event.TransactionSettledEvent;
import com.paymentplatform.common.util.KafkaTopics;
import com.paymentplatform.notification.service.NotificationDeliveryService;
import com.paymentplatform.notification.service.NotificationProducerService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class NotificationEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventConsumer.class);

    private final NotificationProducerService producerService;
    private final NotificationDeliveryService deliveryService;

    @KafkaListener(topics = KafkaTopics.TXN_SETTLED, groupId = "notification-service")
    public void handleTransactionSettled(TransactionSettledEvent event) {
        log.info("Received txn.settled for notification: transactionId={}", event.getTransactionId());

        Map<String, String> payload = Map.of(
                "transactionId", event.getTransactionId().toString(),
                "amount", event.getAmount().toPlainString(),
                "currency", event.getCurrency()
        );

        // Notify source (sender)
        producerService.sendTransactionNotification(
                event.getSourceAccountId(), event.getTransactionId(), "DEBIT", payload);

        // Notify target (receiver)
        producerService.sendTransactionNotification(
                event.getTargetAccountId(), event.getTransactionId(), "CREDIT", payload);
    }

    @KafkaListener(topics = KafkaTopics.NOTIF_SEND, groupId = "notification-consumer")
    public void handleNotificationSend(NotificationEvent event) {
        log.info("Delivering notification: userId={}, type={}, channel={}",
                event.getUserId(), event.getType(), event.getChannel());
        deliveryService.deliver(event);
    }
}
