package com.paymentplatform.payment.service;

import com.paymentplatform.common.dto.event.CompensationRequiredEvent;
import com.paymentplatform.common.dto.event.TransactionCreatedEvent;
import com.paymentplatform.common.dto.event.TransactionSettledEvent;
import com.paymentplatform.common.dto.request.CreditRequest;
import com.paymentplatform.common.util.KafkaTopics;
import com.paymentplatform.payment.kafka.AccountServiceClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentProcessingService {

    private static final Logger log = LoggerFactory.getLogger(PaymentProcessingService.class);

    private final AccountServiceClient accountServiceClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @CircuitBreaker(name = "accountService", fallbackMethod = "creditFallback")
    public void processCredit(TransactionCreatedEvent event) {
        log.info("Processing credit for transaction: transactionId={}, targetAccount={}, amount={}",
                event.getTransactionId(), event.getTargetAccountId(), event.getAmount());

        CreditRequest creditRequest = CreditRequest.builder()
                .amount(event.getAmount())
                .idempotencyKey("credit-" + event.getTransactionId())
                .description("Credit for transaction: " + event.getTransactionId())
                .build();

        accountServiceClient.credit(event.getTargetAccountId(), creditRequest);

        // Publish txn.settled event
        TransactionSettledEvent settledEvent = TransactionSettledEvent.builder()
                .eventId(UUID.randomUUID())
                .transactionId(event.getTransactionId())
                .sourceAccountId(event.getSourceAccountId())
                .targetAccountId(event.getTargetAccountId())
                .amount(event.getAmount())
                .currency(event.getCurrency())
                .correlationId(event.getCorrelationId())
                .settledAt(Instant.now())
                .build();

        kafkaTemplate.send(KafkaTopics.TXN_SETTLED, event.getTargetAccountId().toString(), settledEvent);
        log.info("Published txn.settled event: transactionId={}", event.getTransactionId());
    }

    @SuppressWarnings("unused")
    private void creditFallback(TransactionCreatedEvent event, Throwable t) {
        log.error("Credit failed for transaction: transactionId={}, error={}",
                event.getTransactionId(), t.getMessage());

        // Publish compensation event to reverse the debit
        CompensationRequiredEvent compensationEvent = CompensationRequiredEvent.builder()
                .eventId(UUID.randomUUID())
                .transactionId(event.getTransactionId())
                .sourceAccountId(event.getSourceAccountId())
                .amount(event.getAmount())
                .currency(event.getCurrency())
                .failureReason("Credit failed: " + t.getMessage())
                .correlationId(event.getCorrelationId())
                .timestamp(Instant.now())
                .build();

        kafkaTemplate.send(KafkaTopics.TXN_COMPENSATION_REQUIRED,
                event.getSourceAccountId().toString(), compensationEvent);
        log.info("Published compensation event: transactionId={}", event.getTransactionId());
    }
}
