package com.paymentplatform.fraud.rule;

import com.paymentplatform.common.dto.event.TransactionCreatedEvent;

public interface FraudRule {
    String getRuleName();
    FraudRuleResult evaluate(TransactionCreatedEvent event);
}
