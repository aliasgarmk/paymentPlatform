package com.paymentplatform.fraud.service;

import com.paymentplatform.common.dto.event.FraudAlertEvent;
import com.paymentplatform.common.dto.event.TransactionCreatedEvent;
import com.paymentplatform.common.util.KafkaTopics;
import com.paymentplatform.fraud.rule.FraudRule;
import com.paymentplatform.fraud.rule.FraudRuleResult;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FraudDetectionService {

    private static final Logger log = LoggerFactory.getLogger(FraudDetectionService.class);

    private final List<FraudRule> fraudRules;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${fraud.alert-threshold:0.6}")
    private double alertThreshold;

    @Value("${fraud.shadow-mode:false}")
    private boolean shadowMode;

    public void evaluateTransaction(TransactionCreatedEvent event) {
        log.info("Evaluating transaction for fraud: transactionId={}", event.getTransactionId());

        double maxScore = 0.0;
        String triggeredRule = null;

        for (FraudRule rule : fraudRules) {
            FraudRuleResult result = rule.evaluate(event);
            if (result.isFlagged() && result.getScore() > maxScore) {
                maxScore = result.getScore();
                triggeredRule = result.getRuleName() + ": " + result.getReason();
            }
        }

        if (maxScore >= alertThreshold) {
            if (shadowMode) {
                log.warn("[SHADOW MODE] Fraud detected but not alerting: transactionId={}, score={}, rule={}",
                        event.getTransactionId(), maxScore, triggeredRule);
                return;
            }

            FraudAlertEvent alertEvent = FraudAlertEvent.builder()
                    .eventId(UUID.randomUUID())
                    .transactionId(event.getTransactionId())
                    .accountId(event.getSourceAccountId())
                    .fraudScore(maxScore)
                    .ruleTriggered(triggeredRule)
                    .correlationId(event.getCorrelationId())
                    .timestamp(Instant.now())
                    .build();

            kafkaTemplate.send(KafkaTopics.FRAUD_ALERT, event.getSourceAccountId().toString(), alertEvent);
            log.warn("Fraud alert published: transactionId={}, score={}, rule={}",
                    event.getTransactionId(), maxScore, triggeredRule);
        } else {
            log.info("Transaction passed fraud checks: transactionId={}, maxScore={}",
                    event.getTransactionId(), maxScore);
        }
    }
}
