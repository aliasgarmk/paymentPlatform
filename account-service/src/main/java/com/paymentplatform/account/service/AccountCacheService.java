package com.paymentplatform.account.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentplatform.common.dto.response.BalanceResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountCacheService {

    private static final Logger log = LoggerFactory.getLogger(AccountCacheService.class);
    private static final String BALANCE_KEY_PREFIX = "balance:";
    private static final Duration BALANCE_TTL = Duration.ofSeconds(5);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public BalanceResponse getCachedBalance(UUID accountId) {
        try {
            String key = BALANCE_KEY_PREFIX + accountId;
            String json = redisTemplate.opsForValue().get(key);
            if (json != null) {
                BalanceResponse response = objectMapper.readValue(json, BalanceResponse.class);
                response.setFromCache(true);
                return response;
            }
        } catch (Exception e) {
            log.warn("Failed to read balance cache for account {}: {}", accountId, e.getMessage());
        }
        return null;
    }

    public void cacheBalance(UUID accountId, BalanceResponse response) {
        try {
            String key = BALANCE_KEY_PREFIX + accountId;
            String json = objectMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(key, json, BALANCE_TTL);
        } catch (JsonProcessingException e) {
            log.warn("Failed to cache balance for account {}: {}", accountId, e.getMessage());
        }
    }

    public void evictBalance(UUID accountId) {
        String key = BALANCE_KEY_PREFIX + accountId;
        redisTemplate.delete(key);
    }
}
