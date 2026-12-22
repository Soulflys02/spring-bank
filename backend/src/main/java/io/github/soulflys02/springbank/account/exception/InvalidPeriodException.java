package io.github.soulflys02.springbank.account.exception;

import java.time.LocalDate;

public class InvalidPeriodException extends RuntimeException {
    public InvalidPeriodException(LocalDate from, LocalDate to) {
        super("Invalid period: " + from + " to " + to);
    }
}
