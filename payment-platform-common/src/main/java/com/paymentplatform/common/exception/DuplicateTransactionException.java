package com.paymentplatform.common.exception;

public class DuplicateTransactionException extends RuntimeException {
    public DuplicateTransactionException(String idempotencyHash) {
        super("Duplicate transaction detected for idempotency hash: " + idempotencyHash);
    }
}
