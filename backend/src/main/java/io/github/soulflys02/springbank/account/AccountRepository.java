package io.github.soulflys02.springbank.account;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AccountRepository extends JpaRepository<Account, UUID> {
    @Query(value = "SELECT nextval('account_number_seq')", nativeQuery = true)
    long nextAccountNumber();

    @Query("""
            SELECT new io.github.soulflys02.springbank.account.AccountResponse(
                a.id,
                a.iban,
                (SELECT COALESCE(SUM(e.amount), 0) FROM Entry e WHERE e.account = a))
            FROM Account a
            WHERE a.customer.keycloakId = :keycloakId
            ORDER BY a.createdAt
            """)
    List<AccountResponse> findAllWithBalance(String keycloakId);

    @Query("""
            SELECT new io.github.soulflys02.springbank.account.AccountResponse(
                a.id,
                a.iban,
                (SELECT COALESCE(SUM(e.amount), 0) FROM Entry e WHERE e.account = a))
            FROM Account a
            WHERE a.id = :id AND a.customer.keycloakId = :keycloakId
            """)
    Optional<AccountResponse> findWithBalance(UUID id, String keycloakId);
}
