package io.github.soulflys02.springbank.account;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Entry {
    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Account account;
    private BigDecimal amount;
    @CreationTimestamp
    private Instant createdAt;

    public Entry(Account account, BigDecimal amount) {
        this.account = account;
        this.amount = amount;
    }

    protected Entry() {
    }
}
