package io.github.soulflys02.springbank.account.exception;

import java.util.UUID;

public class BalanceNotEmptyException extends RuntimeException {
    public BalanceNotEmptyException(UUID id) {
        super("Cannot close an account whose balance is not zero: " + id);
    }
}
