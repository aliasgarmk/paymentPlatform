package com.paymentplatform.common.dto.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationEvent {
    private UUID eventId;
    private UUID userId;
    private String type;
    private String templateId;
    private String channel;
    private Map<String, String> payload;
    private String correlationId;
    private Instant timestamp;
}
