package com.paymentplatform.common.exception;

import java.util.UUID;

public class AccountFrozenException extends RuntimeException {
    public AccountFrozenException(UUID accountId) {
        super("Account is frozen and cannot process transactions: " + accountId);
    }
}
