package io.github.soulflys02.springbank.account.exception;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException() {
        super("Insufficient funds for the transfer.");
    }
}
