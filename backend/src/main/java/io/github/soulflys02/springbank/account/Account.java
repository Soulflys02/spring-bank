package io.github.soulflys02.springbank.account;

import io.github.soulflys02.springbank.account.exception.BalanceNotEmptyException;
import io.github.soulflys02.springbank.account.exception.InsufficientFundsException;
import io.github.soulflys02.springbank.customer.Customer;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UuidGenerator;

@Entity
@DynamicUpdate
public class Account {
    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Customer customer;

    private String name;
    private String iban;
    private BigDecimal balance = BigDecimal.ZERO;

    @CreationTimestamp
    private Instant createdAt;

    private Instant closedAt;

    public Account(Customer customer, String name, String iban) {
        this.customer = customer;
        this.name = name;
        this.iban = iban;
    }

    protected Account() {}

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIban() {
        return iban;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    /**
     * Adds a credit to the balance. The caller records the matching {@link Entry} in the same
     * transaction, so that the balance always equals the sum of the account's entries.
     *
     * @param amount strictly positive, with at most two decimals (validated at the API boundary, not here)
     */
    public void credit(BigDecimal amount) {
        this.balance = this.balance.add(amount);
    }

    /**
     * Subtracts a debit from the balance. The caller records the matching {@link Entry} in the same
     * transaction, so that the balance always equals the sum of the account's entries.
     *
     * @param amount strictly positive, with at most two decimals (validated at the API boundary, not here)
     * @throws InsufficientFundsException if the balance would become negative
     */
    public void debit(BigDecimal amount) {
        if (this.balance.subtract(amount).compareTo(BigDecimal.ZERO) < 0) {
            throw new InsufficientFundsException();
        }
        this.balance = this.balance.subtract(amount);
    }

    public boolean isClosed() {
        return this.closedAt != null;
    }

    /**
     * Closes the account. The caller locks it first (see {@link AccountRepository}), so that no credit can land on it
     * between the balance check and the commit.
     *
     * @throws BalanceNotEmptyException if the balance is not zero
     */
    public void close() {
        if (this.balance.compareTo(BigDecimal.ZERO) != 0) {
            throw new BalanceNotEmptyException(id);
        }
        this.closedAt = Instant.now();
    }
}
