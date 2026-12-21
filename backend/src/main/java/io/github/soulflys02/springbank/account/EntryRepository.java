package io.github.soulflys02.springbank.account;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EntryRepository extends JpaRepository<Entry, UUID> {

    Page<Entry> findAllByAccountIdOrderByCreatedAtDescIdDesc(UUID accountId, Pageable pageable);

    Optional<Entry> findByAccountIdAndIdempotencyKey(UUID accountId, UUID idempotencyKey);

    void deleteAllByAccountCustomerId(UUID customerId);
}
