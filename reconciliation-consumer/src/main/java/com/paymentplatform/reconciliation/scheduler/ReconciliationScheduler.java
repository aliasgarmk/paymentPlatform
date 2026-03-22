package com.paymentplatform.reconciliation.scheduler;

import com.paymentplatform.reconciliation.service.ReconciliationService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReconciliationScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationScheduler.class);

    private final ReconciliationService reconciliationService;

    @Scheduled(fixedRateString = "${reconciliation.interval-ms:2400000}")
    public void runScheduledReconciliation() {
        log.info("Starting scheduled reconciliation run");
        reconciliationService.runReconciliation();
        log.info("Completed scheduled reconciliation run");
    }
}
