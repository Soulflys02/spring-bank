package io.github.soulflys02.springbank.account.exception;

public class IdempotencyKeyAlreadyUsedException extends RuntimeException {
    public IdempotencyKeyAlreadyUsedException() {
        super("Idempotency key already used for another request.");
    }
}
