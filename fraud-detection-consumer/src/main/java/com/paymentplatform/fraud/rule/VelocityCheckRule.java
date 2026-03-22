package com.paymentplatform.fraud.rule;

import com.paymentplatform.common.dto.event.TransactionCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class VelocityCheckRule implements FraudRule {

    private static final String VELOCITY_KEY_PREFIX = "fraud:velocity:";

    private final StringRedisTemplate redisTemplate;

    @Value("${fraud.rules.velocity-max-per-hour:20}")
    private long maxTransactionsPerHour;

    @Override
    public String getRuleName() {
        return "VELOCITY_CHECK";
    }

    @Override
    public FraudRuleResult evaluate(TransactionCreatedEvent event) {
        String key = VELOCITY_KEY_PREFIX + event.getSourceAccountId();
        Long count = redisTemplate.opsForValue().increment(key);

        if (count != null && count == 1) {
            redisTemplate.expire(key, Duration.ofHours(1));
        }

        if (count != null && count > maxTransactionsPerHour) {
            return FraudRuleResult.builder()
                    .ruleName(getRuleName())
                    .flagged(true)
                    .score(0.8)
                    .reason("Account " + event.getSourceAccountId() + " exceeded " +
                            maxTransactionsPerHour + " transactions/hour (current: " + count + ")")
                    .build();
        }

        return FraudRuleResult.clean(getRuleName());
    }
}
