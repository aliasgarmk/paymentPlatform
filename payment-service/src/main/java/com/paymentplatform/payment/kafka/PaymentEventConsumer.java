package com.paymentplatform.payment.kafka;

import com.paymentplatform.common.dto.event.TransactionCreatedEvent;
import com.paymentplatform.common.util.KafkaTopics;
import com.paymentplatform.payment.service.PaymentProcessingService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.DltStrategy;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventConsumer.class);

    private final PaymentProcessingService paymentProcessingService;

    @RetryableTopic(
            attempts = "4",
            backoff = @Backoff(delay = 1000, multiplier = 5, maxDelay = 25000),
            dltStrategy = DltStrategy.FAIL_ON_ERROR
    )
    @KafkaListener(topics = KafkaTopics.TXN_CREATED, groupId = "payment-service")
    public void handleTransactionCreated(TransactionCreatedEvent event) {
        log.info("Received txn.created event: transactionId={}, correlationId={}",
                event.getTransactionId(), event.getCorrelationId());
        paymentProcessingService.processCredit(event);
    }
}
