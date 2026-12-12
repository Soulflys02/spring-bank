package io.github.soulflys02.springbank.account;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AccountRepository extends JpaRepository<Account, UUID> {
    @Query(value = "SELECT nextval('account_number_seq')", nativeQuery = true)
    long nextAccountNumber();

    boolean existsByIdAndCustomerKeycloakId(UUID id, String keycloakId);

    List<Account> findAllByCustomerKeycloakIdOrderByCreatedAt(String keycloakId);

    Optional<Account> findByIdAndCustomerKeycloakId(UUID id, String keycloakId);

    @Query("SELECT a.id FROM Account a WHERE a.iban = :iban")
    Optional<UUID> findIdByIban(String iban);

    /**
     * Loads the account and locks its row ({@code SELECT … FOR UPDATE}) until the end of the current transaction.
     * Call it before any other read of the account in the transaction: an account already loaded keeps the balance
     * read before the lock.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Account findWithLockById(UUID id);

    /**
     * Loads the account of this customer and locks its row ({@code SELECT … FOR UPDATE}) until the end of the
     * current transaction. Call it before any other read of the account in the transaction: an account already
     * loaded keeps the balance read before the lock.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Account> findWithLockByIdAndCustomerKeycloakId(UUID id, String keycloakId);
}
