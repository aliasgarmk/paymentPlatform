package com.paymentplatform.fraud.rule;

import com.paymentplatform.common.dto.event.TransactionCreatedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class AmountThresholdRule implements FraudRule {

    @Value("${fraud.rules.amount-threshold:10000}")
    private BigDecimal threshold;

    @Override
    public String getRuleName() {
        return "AMOUNT_THRESHOLD";
    }

    @Override
    public FraudRuleResult evaluate(TransactionCreatedEvent event) {
        if (event.getAmount().compareTo(threshold) > 0) {
            return FraudRuleResult.builder()
                    .ruleName(getRuleName())
                    .flagged(true)
                    .score(0.7)
                    .reason("Transaction amount " + event.getAmount() + " exceeds threshold " + threshold)
                    .build();
        }
        return FraudRuleResult.clean(getRuleName());
    }
}
