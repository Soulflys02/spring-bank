package io.github.soulflys02.springbank.account.exception;

public class BeneficiaryNotFoundException extends RuntimeException {
    public BeneficiaryNotFoundException(String iban) {
        super("Beneficiary account not found: " + iban);
    }
}
