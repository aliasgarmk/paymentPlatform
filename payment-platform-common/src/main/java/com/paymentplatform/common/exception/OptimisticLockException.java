package com.paymentplatform.common.exception;

import java.util.UUID;

public class OptimisticLockException extends RuntimeException {
    public OptimisticLockException(UUID accountId) {
        super("Concurrent modification detected on account: " + accountId);
    }
}
