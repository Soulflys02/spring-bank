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
import java.util.Objects;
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
    private UUID idempotencyKey;

    @CreationTimestamp
    private Instant createdAt;

    private Entry(Account account, Type type, BigDecimal amount, String counterpartyIban, UUID idempotencyKey) {
        this.account = account;
        this.type = type;
        this.amount = amount;
        this.counterpartyIban = counterpartyIban;
        this.idempotencyKey = idempotencyKey;
    }

    protected Entry() {}

    public static Entry deposit(Account account, BigDecimal amount, UUID idempotencyKey) {
        return new Entry(account, Type.DEPOSIT, amount, null, idempotencyKey);
    }

    public static Entry transferOut(Account account, BigDecimal amount, String toIban, UUID idempotencyKey) {
        return new Entry(account, Type.TRANSFER, amount.negate(), toIban, idempotencyKey);
    }

    public static Entry transferIn(Account account, BigDecimal amount, String fromIban) {
        return new Entry(account, Type.TRANSFER, amount, fromIban, null);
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

    public boolean matches(Type type, BigDecimal amount, String counterpartyIban) {
        return this.type == type
                && this.amount.compareTo(amount) == 0
                && Objects.equals(this.counterpartyIban, counterpartyIban);
    }
}
