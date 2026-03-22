package com.paymentplatform.transaction.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paymentplatform.common.dto.response.TransactionResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyService.class);
    private static final String IDEM_KEY_PREFIX = "idem:";
    private static final Duration IDEM_TTL = Duration.ofHours(24);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public TransactionResponse checkIdempotency(String hash) {
        try {
            String key = IDEM_KEY_PREFIX + hash;
            String json = redisTemplate.opsForValue().get(key);
            if (json != null) {
                log.info("Idempotency hit for hash: {}", hash);
                return objectMapper.readValue(json, TransactionResponse.class);
            }
        } catch (Exception e) {
            log.warn("Failed to check idempotency for hash {}: {}", hash, e.getMessage());
        }
        return null;
    }

    public void storeResult(String hash, TransactionResponse response) {
        try {
            String key = IDEM_KEY_PREFIX + hash;
            String json = objectMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(key, json, IDEM_TTL);
        } catch (JsonProcessingException e) {
            log.warn("Failed to store idempotency result for hash {}: {}", hash, e.getMessage());
        }
    }
}
