package com.paymentplatform.reconciliation.service;

import com.paymentplatform.common.util.KafkaTopics;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

@Service
@RequiredArgsConstructor
public class ReconciliationService {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationService.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ReportService reportService;

    private final Queue<ReconciliationRecord> pendingRecords = new ConcurrentLinkedQueue<>();

    public void addSettledTransaction(ReconciliationRecord record) {
        pendingRecords.add(record);
    }

    public void runReconciliation() {
        List<ReconciliationRecord> batch = new ArrayList<>();
        ReconciliationRecord record;
        while ((record = pendingRecords.poll()) != null) {
            batch.add(record);
        }

        if (batch.isEmpty()) {
            log.info("Reconciliation: no settled transactions to process");
            return;
        }

        log.info("Reconciliation: processing {} settled transactions", batch.size());

        // Compute net positions per account
        Map<UUID, BigDecimal> netPositions = new HashMap<>();
        BigDecimal totalDebits = BigDecimal.ZERO;
        BigDecimal totalCredits = BigDecimal.ZERO;

        for (ReconciliationRecord rec : batch) {
            // Source was debited
            netPositions.merge(rec.getSourceAccountId(), rec.getAmount().negate(), BigDecimal::add);
            totalDebits = totalDebits.add(rec.getAmount());

            // Target was credited
            netPositions.merge(rec.getTargetAccountId(), rec.getAmount(), BigDecimal::add);
            totalCredits = totalCredits.add(rec.getAmount());
        }

        // Verify debits == credits
        BigDecimal imbalance = totalDebits.subtract(totalCredits);
        if (imbalance.compareTo(BigDecimal.ZERO) != 0) {
            log.error("RECONCILIATION MISMATCH: totalDebits={}, totalCredits={}, imbalance={}",
                    totalDebits, totalCredits, imbalance);

            Map<String, Object> mismatchEvent = Map.of(
                    "eventId", UUID.randomUUID().toString(),
                    "totalDebits", totalDebits.toPlainString(),
                    "totalCredits", totalCredits.toPlainString(),
                    "imbalance", imbalance.toPlainString(),
                    "transactionCount", batch.size()
            );
            kafkaTemplate.send(KafkaTopics.RECONCILIATION_MISMATCH, "recon", mismatchEvent);
        } else {
            log.info("Reconciliation balanced: totalDebits={}, totalCredits={}, transactions={}",
                    totalDebits, totalCredits, batch.size());
        }

        // Generate report
        reportService.generateReport(batch, netPositions);
    }
}
