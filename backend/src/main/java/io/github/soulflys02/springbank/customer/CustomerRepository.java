package io.github.soulflys02.springbank.customer;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    Optional<Customer> findByKeycloakIdAndClosedAtIsNull(String keycloakId);

    boolean existsByKeycloakId(String keycloakId);

    List<Customer> findAllByClosedAtBefore(Instant limit);
}
