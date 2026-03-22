package com.paymentplatform.transaction.kafka;

import com.paymentplatform.common.dto.event.CompensationRequiredEvent;
import com.paymentplatform.common.dto.event.FraudAlertEvent;
import com.paymentplatform.common.dto.event.TransactionSettledEvent;
import com.paymentplatform.common.dto.request.CreditRequest;
import com.paymentplatform.common.util.KafkaTopics;
import com.paymentplatform.transaction.client.AccountServiceClient;
import com.paymentplatform.transaction.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TransactionEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(TransactionEventConsumer.class);

    private final TransactionService transactionService;
    private final AccountServiceClient accountServiceClient;

    @KafkaListener(topics = KafkaTopics.TXN_SETTLED, groupId = "transaction-service")
    public void handleTransactionSettled(TransactionSettledEvent event) {
        log.info("Received txn.settled event: transactionId={}, correlationId={}",
                event.getTransactionId(), event.getCorrelationId());
        transactionService.settleTransaction(event.getTransactionId());
    }

    @KafkaListener(topics = KafkaTopics.FRAUD_ALERT, groupId = "transaction-service")
    public void handleFraudAlert(FraudAlertEvent event) {
        log.info("Received fraud.alert event: transactionId={}, score={}, rule={}",
                event.getTransactionId(), event.getFraudScore(), event.getRuleTriggered());
        transactionService.markUnderReview(event.getTransactionId());
    }

    @KafkaListener(topics = KafkaTopics.TXN_COMPENSATION_REQUIRED, groupId = "transaction-service")
    public void handleCompensationRequired(CompensationRequiredEvent event) {
        log.info("Received compensation event: transactionId={}, sourceAccountId={}",
                event.getTransactionId(), event.getSourceAccountId());

        try {
            // Credit back the source account
            CreditRequest creditRequest = CreditRequest.builder()
                    .amount(event.getAmount())
                    .idempotencyKey("compensation-" + event.getTransactionId())
                    .description("Compensation for failed transaction: " + event.getTransactionId())
                    .build();

            accountServiceClient.credit(event.getSourceAccountId(), creditRequest);

            transactionService.failTransaction(event.getTransactionId(), event.getFailureReason());
            log.info("Compensation completed: transactionId={}", event.getTransactionId());
        } catch (Exception e) {
            log.error("Compensation failed: transactionId={}, error={}",
                    event.getTransactionId(), e.getMessage());
        }
    }
}
