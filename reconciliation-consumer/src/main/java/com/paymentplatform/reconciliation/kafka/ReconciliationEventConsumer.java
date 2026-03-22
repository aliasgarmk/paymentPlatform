package com.paymentplatform.reconciliation.kafka;

import com.paymentplatform.common.dto.event.TransactionSettledEvent;
import com.paymentplatform.common.util.KafkaTopics;
import com.paymentplatform.reconciliation.service.ReconciliationRecord;
import com.paymentplatform.reconciliation.service.ReconciliationService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReconciliationEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationEventConsumer.class);

    private final ReconciliationService reconciliationService;

    @KafkaListener(topics = KafkaTopics.TXN_SETTLED, groupId = "reconciliation-consumer")
    public void handleTransactionSettled(TransactionSettledEvent event) {
        log.info("Received txn.settled for reconciliation: transactionId={}", event.getTransactionId());

        ReconciliationRecord record = ReconciliationRecord.builder()
                .transactionId(event.getTransactionId())
                .sourceAccountId(event.getSourceAccountId())
                .targetAccountId(event.getTargetAccountId())
                .amount(event.getAmount())
                .currency(event.getCurrency())
                .settledAt(event.getSettledAt())
                .build();

        reconciliationService.addSettledTransaction(record);
    }
}
