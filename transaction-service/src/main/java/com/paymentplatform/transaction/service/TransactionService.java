package com.paymentplatform.transaction.service;

import com.paymentplatform.common.dto.event.TransactionCreatedEvent;
import com.paymentplatform.common.dto.request.DebitRequest;
import com.paymentplatform.common.dto.request.TransferRequest;
import com.paymentplatform.common.dto.response.TransactionResponse;
import com.paymentplatform.common.exception.DuplicateTransactionException;
import com.paymentplatform.common.exception.TransactionNotFoundException;
import com.paymentplatform.common.util.IdempotencyUtil;
import com.paymentplatform.common.util.KafkaTopics;
import com.paymentplatform.transaction.client.AccountServiceClient;
import com.paymentplatform.transaction.entity.Transaction;
import com.paymentplatform.transaction.entity.Transaction.TransactionStatus;
import com.paymentplatform.transaction.kafka.TransactionEventProducer;
import com.paymentplatform.transaction.repository.TransactionRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository transactionRepository;
    private final AccountServiceClient accountServiceClient;
    private final TransactionEventProducer eventProducer;
    private final IdempotencyService idempotencyService;

    @Transactional
    @CircuitBreaker(name = "accountService", fallbackMethod = "transferFallback")
    public TransactionResponse initiateTransfer(TransferRequest request, String correlationId) {
        // Step 1: Idempotency check
        String idempotencyHash = IdempotencyUtil.computeHash(
                request.getSourceAccountId(),
                request.getTargetAccountId(),
                request.getAmount(),
                request.getClientRef());

        TransactionResponse cached = idempotencyService.checkIdempotency(idempotencyHash);
        if (cached != null) {
            return cached;
        }

        // Also check DB for idempotency
        var existing = transactionRepository.findByIdempotencyHash(idempotencyHash);
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        // Step 2: Reserve funds (debit source account)
        DebitRequest debitRequest = DebitRequest.builder()
                .amount(request.getAmount())
                .idempotencyKey(idempotencyHash)
                .description(request.getDescription())
                .build();

        accountServiceClient.debit(request.getSourceAccountId(), debitRequest);

        // Step 3: Persist transaction as PENDING
        Transaction transaction = Transaction.builder()
                .sourceAccountId(request.getSourceAccountId())
                .targetAccountId(request.getTargetAccountId())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(TransactionStatus.PENDING)
                .idempotencyHash(idempotencyHash)
                .build();

        transaction = transactionRepository.save(transaction);
        log.info("Transaction created: id={}, correlationId={}", transaction.getId(), correlationId);

        // Step 4: Emit txn.created event
        TransactionCreatedEvent event = TransactionCreatedEvent.builder()
                .eventId(UUID.randomUUID())
                .transactionId(transaction.getId())
                .sourceAccountId(request.getSourceAccountId())
                .targetAccountId(request.getTargetAccountId())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .correlationId(correlationId)
                .timestamp(Instant.now())
                .build();

        eventProducer.publishTransactionCreated(event);

        TransactionResponse response = toResponse(transaction);
        idempotencyService.storeResult(idempotencyHash, response);
        return response;
    }

    public TransactionResponse getTransaction(UUID transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));
        return toResponse(transaction);
    }

    public Page<TransactionResponse> getTransactionsByAccount(UUID accountId, Pageable pageable) {
        return transactionRepository.findBySourceAccountIdOrTargetAccountId(accountId, accountId, pageable)
                .map(this::toResponse);
    }

    @Transactional
    public void settleTransaction(UUID transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));

        if (transaction.getStatus() == TransactionStatus.SETTLED) {
            log.info("Transaction already settled: id={}", transactionId);
            return;
        }

        transaction.setStatus(TransactionStatus.SETTLED);
        transaction.setSettledAt(Instant.now());
        transactionRepository.save(transaction);
        log.info("Transaction settled: id={}", transactionId);
    }

    @Transactional
    public void failTransaction(UUID transactionId, String reason) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));

        transaction.setStatus(TransactionStatus.FAILED);
        transaction.setFailureReason(reason);
        transactionRepository.save(transaction);
        log.info("Transaction failed: id={}, reason={}", transactionId, reason);
    }

    @Transactional
    public void markUnderReview(UUID transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));

        transaction.setStatus(TransactionStatus.UNDER_REVIEW);
        transactionRepository.save(transaction);
        log.info("Transaction marked for review: id={}", transactionId);
    }

    @SuppressWarnings("unused")
    private TransactionResponse transferFallback(TransferRequest request, String correlationId, Throwable t) {
        log.error("Circuit breaker open for account-service. Transfer failed: correlationId={}, error={}",
                correlationId, t.getMessage());
        throw new RuntimeException("Account service is temporarily unavailable. Please retry.", t);
    }

    private TransactionResponse toResponse(Transaction txn) {
        return TransactionResponse.builder()
                .id(txn.getId())
                .sourceAccountId(txn.getSourceAccountId())
                .targetAccountId(txn.getTargetAccountId())
                .amount(txn.getAmount())
                .currency(txn.getCurrency())
                .status(txn.getStatus().name())
                .failureReason(txn.getFailureReason())
                .idempotencyHash(txn.getIdempotencyHash())
                .createdAt(txn.getCreatedAt())
                .settledAt(txn.getSettledAt())
                .build();
    }
}
