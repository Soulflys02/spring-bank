package io.github.soulflys02.springbank.account;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/**
 * The {@code findWithLock…} and {@code findAllWithLock…} methods lock the rows they load until the end of the current
 * transaction. Call them before any other read of the same accounts in the transaction: an account already loaded keeps
 * the balance read before the lock. Those that lock several accounts always do it in the order of the ids, so that two
 * transactions cannot deadlock.
 */
public interface AccountRepository extends JpaRepository<Account, UUID> {
    @Query(value = "SELECT nextval('account_number_seq')", nativeQuery = true)
    long nextAccountNumber();

    boolean existsByIdAndCustomerKeycloakIdAndClosedAtIsNull(UUID id, String keycloakId);

    List<Account> findAllByCustomerKeycloakIdAndClosedAtIsNullOrderByCreatedAtAscIdAsc(String keycloakId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Account> findAllWithLockByCustomerKeycloakIdAndClosedAtIsNullOrderById(String keycloakId);

    Optional<Account> findByIdAndCustomerKeycloakIdAndClosedAtIsNull(UUID id, String keycloakId);

    @Query("SELECT a.id FROM Account a WHERE a.iban = :iban")
    Optional<UUID> findIdByIban(String iban);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Account> findAllWithLockByIdInOrderById(List<UUID> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Account> findWithLockByIdAndCustomerKeycloakIdAndClosedAtIsNull(UUID id, String keycloakId);

    void deleteAllByCustomerId(UUID customerId);
}
