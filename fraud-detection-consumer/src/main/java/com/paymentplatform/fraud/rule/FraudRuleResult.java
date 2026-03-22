package com.paymentplatform.fraud.rule;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudRuleResult {
    private String ruleName;
    private boolean flagged;
    private double score;
    private String reason;

    public static FraudRuleResult clean(String ruleName) {
        return FraudRuleResult.builder()
                .ruleName(ruleName)
                .flagged(false)
                .score(0.0)
                .build();
    }
}
