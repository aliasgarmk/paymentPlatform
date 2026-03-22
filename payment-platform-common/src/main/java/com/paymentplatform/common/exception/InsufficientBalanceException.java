package com.paymentplatform.common.exception;

import java.math.BigDecimal;
import java.util.UUID;

public class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException(UUID accountId, BigDecimal requested, BigDecimal available) {
        super(String.format("Insufficient balance on account %s: requested=%s, available=%s",
                accountId, requested, available));
    }
}
