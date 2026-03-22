package com.paymentplatform.fraud.kafka;

import com.paymentplatform.common.dto.event.TransactionCreatedEvent;
import com.paymentplatform.common.util.KafkaTopics;
import com.paymentplatform.fraud.service.FraudDetectionService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FraudEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(FraudEventConsumer.class);

    private final FraudDetectionService fraudDetectionService;

    @KafkaListener(topics = KafkaTopics.TXN_CREATED, groupId = "fraud-detection")
    public void handleTransactionCreated(TransactionCreatedEvent event) {
        log.info("Received txn.created for fraud evaluation: transactionId={}", event.getTransactionId());
        fraudDetectionService.evaluateTransaction(event);
    }
}
