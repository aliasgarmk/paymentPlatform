package com.paymentplatform.notification.service;

import com.paymentplatform.common.dto.event.NotificationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(NotificationDeliveryService.class);

    public void deliver(NotificationEvent event) {
        // In production, this would dispatch to email/SMS/push providers.
        // For this portfolio project, we log the delivery as a simulation.
        switch (event.getChannel()) {
            case "EMAIL" -> deliverEmail(event);
            case "SMS" -> deliverSms(event);
            case "PUSH" -> deliverPush(event);
            default -> log.warn("Unknown notification channel: {}", event.getChannel());
        }
    }

    private void deliverEmail(NotificationEvent event) {
        log.info("[EMAIL] Delivering to userId={}, template={}, payload={}",
                event.getUserId(), event.getTemplateId(), event.getPayload());
    }

    private void deliverSms(NotificationEvent event) {
        log.info("[SMS] Delivering to userId={}, template={}, payload={}",
                event.getUserId(), event.getTemplateId(), event.getPayload());
    }

    private void deliverPush(NotificationEvent event) {
        log.info("[PUSH] Delivering to userId={}, template={}, payload={}",
                event.getUserId(), event.getTemplateId(), event.getPayload());
    }
}
