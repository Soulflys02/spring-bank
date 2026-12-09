package io.github.soulflys02.springbank.account;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

@Entity
public class Entry {
    public enum Type {
        DEPOSIT,
        TRANSFER,
    }

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Account account;

    @Enumerated(EnumType.STRING)
    private Type type;

    private BigDecimal amount;
    private String counterpartyIban;

    @CreationTimestamp
    private Instant createdAt;

    private Entry(Account account, Type type, BigDecimal amount, String counterpartyIban) {
        this.account = account;
        this.type = type;
        this.amount = amount;
        this.counterpartyIban = counterpartyIban;
    }

    protected Entry() {}

    public static Entry deposit(Account account, BigDecimal amount) {
        return new Entry(account, Type.DEPOSIT, amount, null);
    }

    public static Entry transferOut(Account account, BigDecimal amount, String toIban) {
        return new Entry(account, Type.TRANSFER, amount.negate(), toIban);
    }

    public static Entry transferIn(Account account, BigDecimal amount, String fromIban) {
        return new Entry(account, Type.TRANSFER, amount, fromIban);
    }

    public UUID getId() {
        return id;
    }

    public Type getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCounterpartyIban() {
        return counterpartyIban;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
