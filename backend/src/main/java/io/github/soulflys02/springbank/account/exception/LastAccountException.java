package io.github.soulflys02.springbank.account.exception;

import java.util.UUID;

public class LastAccountException extends RuntimeException {
    public LastAccountException(UUID id) {
        super("Cannot close the customer's last open account: " + id);
    }
}
