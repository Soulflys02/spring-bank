package io.github.soulflys02.springbank.account;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EntryRepository extends JpaRepository<Entry, UUID> {

    Page<Entry> findAllByAccountIdOrderByCreatedAtDescIdDesc(UUID accountId, Pageable pageable);

    Optional<Entry> findByAccountIdAndIdempotencyKey(UUID accountId, UUID idempotencyKey);

    void deleteAllByAccountCustomerId(UUID customerId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Entry e WHERE e.account.id = :accountId AND e.createdAt < :start")
    BigDecimal sumAmountBefore(UUID accountId, Instant start);

    @Query("""
        SELECT e FROM Entry e
        WHERE e.account.id = :accountId AND e.createdAt >= :start AND e.createdAt < :end
        ORDER BY e.createdAt, e.id
        """)
    List<Entry> findAllInPeriod(UUID accountId, Instant start, Instant end);
}
