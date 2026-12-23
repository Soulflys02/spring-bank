package io.github.soulflys02.springbank.customer;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    Optional<Customer> findByKeycloakIdAndClosedAtIsNull(String keycloakId);

    // Opening an account and closing the customer both take this lock first, so that no account outlives its customer
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Customer> findWithLockByKeycloakIdAndClosedAtIsNull(String keycloakId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Customer> findWithLockByKeycloakId(String keycloakId);

    boolean existsByKeycloakId(String keycloakId);

    List<Customer> findAllByClosedAtBefore(Instant limit);
}
