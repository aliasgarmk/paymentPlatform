package com.paymentplatform.transaction.config;

import com.paymentplatform.common.exception.AccountFrozenException;
import com.paymentplatform.common.exception.AccountNotFoundException;
import com.paymentplatform.common.exception.InsufficientBalanceException;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.UUID;

@Configuration
public class FeignErrorDecoder {

    @Bean
    public ErrorDecoder errorDecoder() {
        return (methodKey, response) -> {
            String body = extractBody(response);

            return switch (response.status()) {
                case 404 -> new AccountNotFoundException(UUID.fromString("00000000-0000-0000-0000-000000000000"));
                case 422 -> {
                    if (body.contains("Insufficient balance")) {
                        yield new InsufficientBalanceException(
                                UUID.fromString("00000000-0000-0000-0000-000000000000"),
                                BigDecimal.ZERO, BigDecimal.ZERO);
                    } else if (body.contains("frozen")) {
                        yield new AccountFrozenException(
                                UUID.fromString("00000000-0000-0000-0000-000000000000"));
                    }
                    yield new RuntimeException("Unprocessable entity from account service: " + body);
                }
                case 409 -> new RuntimeException("Conflict from account service: " + body);
                default -> new ErrorDecoder.Default().decode(methodKey, response);
            };
        };
    }

    private String extractBody(Response response) {
        try {
            if (response.body() != null) {
                return new String(response.body().asInputStream().readAllBytes());
            }
        } catch (Exception ignored) {
        }
        return "";
    }
}
