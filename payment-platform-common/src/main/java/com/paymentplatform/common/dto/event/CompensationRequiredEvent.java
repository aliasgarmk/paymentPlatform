package com.paymentplatform.common.dto.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompensationRequiredEvent {
    private UUID eventId;
    private UUID transactionId;
    private UUID sourceAccountId;
    private BigDecimal amount;
    private String currency;
    private String failureReason;
    private String correlationId;
    private Instant timestamp;
}
