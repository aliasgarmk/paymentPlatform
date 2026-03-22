package com.paymentplatform.transaction.kafka;

import com.paymentplatform.common.dto.event.TransactionCreatedEvent;
import com.paymentplatform.common.util.KafkaTopics;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TransactionEventProducer {

    private static final Logger log = LoggerFactory.getLogger(TransactionEventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishTransactionCreated(TransactionCreatedEvent event) {
        String key = event.getSourceAccountId().toString();
        kafkaTemplate.send(KafkaTopics.TXN_CREATED, key, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish txn.created event: transactionId={}, error={}",
                                event.getTransactionId(), ex.getMessage());
                    } else {
                        log.info("Published txn.created event: transactionId={}, partition={}, offset={}",
                                event.getTransactionId(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}
