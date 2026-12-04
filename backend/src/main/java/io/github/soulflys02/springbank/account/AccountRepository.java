package io.github.soulflys02.springbank.account;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AccountRepository extends JpaRepository<Account, UUID> {
    @Query(value = "SELECT nextval('account_number_seq')", nativeQuery = true)
    long nextAccountNumber();

    List<Account> findAllByCustomerKeycloakIdOrderByCreatedAt(String keycloakId);

    Optional<Account> findByIdAndCustomerKeycloakId(UUID id, String keycloakId);

    Optional<Account> findByIban(String iban);
}
