package io.github.soulflys02.springbank.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

// matches() never looks at the account, so the entries are built without one.
class EntryTests {
    private static final String BOB_IBAN = "LU089990000000000002";
    private static final String CHARLIE_IBAN = "LU629990000000000003";

    @Test
    void aDepositMatchesTheSameDeposit() {
        Entry deposit = Entry.deposit(null, new BigDecimal("100.00"), UUID.randomUUID());

        assertThat(deposit.matches(Entry.Type.DEPOSIT, new BigDecimal("100.00"), null)).isTrue();
    }

    @Test
    void aTransferMatchesTheSameAmountWrittenDifferently() {
        // A transfer out is stored with a negative amount.
        Entry transfer = Entry.transferOut(null, new BigDecimal("20.00"), BOB_IBAN, UUID.randomUUID());

        assertThat(transfer.matches(Entry.Type.TRANSFER, new BigDecimal("-20.0"), BOB_IBAN)).isTrue();
    }

    @Test
    void aTransferDoesNotMatchAnotherAmount() {
        Entry transfer = Entry.transferOut(null, new BigDecimal("20.00"), BOB_IBAN, UUID.randomUUID());

        assertThat(transfer.matches(Entry.Type.TRANSFER, new BigDecimal("-30.00"), BOB_IBAN)).isFalse();
    }

    @Test
    void aTransferDoesNotMatchAnotherBeneficiary() {
        Entry transfer = Entry.transferOut(null, new BigDecimal("20.00"), BOB_IBAN, UUID.randomUUID());

        assertThat(transfer.matches(Entry.Type.TRANSFER, new BigDecimal("-20.00"), CHARLIE_IBAN)).isFalse();
    }

    @Test
    void aDepositDoesNotMatchATransfer() {
        Entry deposit = Entry.deposit(null, new BigDecimal("20.00"), UUID.randomUUID());

        assertThat(deposit.matches(Entry.Type.TRANSFER, new BigDecimal("20.00"), null)).isFalse();
    }
}
