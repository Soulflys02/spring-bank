package io.github.soulflys02.springbank.customer;

import static io.github.soulflys02.springbank.TestData.ADA_KEYCLOAK_ID;
import static io.github.soulflys02.springbank.TestData.BOB_KEYCLOAK_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import io.github.soulflys02.springbank.TestData;
import io.github.soulflys02.springbank.TestcontainersConfiguration;
import io.github.soulflys02.springbank.account.AccountRepository;
import io.github.soulflys02.springbank.account.AccountService;
import io.github.soulflys02.springbank.account.EntryRepository;
import io.github.soulflys02.springbank.account.dto.AccountResponse;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@Import({TestcontainersConfiguration.class, TestData.class})
class CustomerServiceTests {
    @Autowired
    private CustomerService customerService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private EntryRepository entryRepository;

    @Autowired
    private TestData testData;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoBean
    private KeycloakUsers keycloakUsers;

    @BeforeEach
    void emptyTables() {
        testData.emptyTables();
    }

    @Test
    void deletesCustomersClosedMoreThanFiveYearsAgoWithTheirAccountsAndEntries() {
        AccountResponse adaAccount = testData.openAccountFor(ADA_KEYCLOAK_ID, "Ada", "Lovelace");
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Martin");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        accountService.transfer(
                adaAccount.id(), ADA_KEYCLOAK_ID, bobAccount.iban(), new BigDecimal("100.00"), UUID.randomUUID());
        customerService.close(ADA_KEYCLOAK_ID);
        jdbcClient
                .sql("UPDATE customer SET closed_at = now() - interval '5 years 1 day' WHERE keycloak_id = ?")
                .param(ADA_KEYCLOAK_ID)
                .update();

        customerService.deleteAllClosedCustomers();

        assertThat(customerRepository.existsByKeycloakId(ADA_KEYCLOAK_ID)).isFalse();
        assertThat(accountRepository.findById(adaAccount.id())).isEmpty();
        assertThat(customerRepository.existsByKeycloakId(BOB_KEYCLOAK_ID)).isTrue();
        assertThat(accountRepository.findById(bobAccount.id())).isPresent();
        // Only the entry of the transfer received by Bob is left
        assertThat(entryRepository.count()).isEqualTo(1);
    }

    @Test
    void keepsCustomersClosedLessThanFiveYearsAgo() {
        AccountResponse adaAccount = testData.openAccountFor(ADA_KEYCLOAK_ID, "Ada", "Lovelace");
        customerService.close(ADA_KEYCLOAK_ID);

        customerService.deleteAllClosedCustomers();

        assertThat(customerRepository.existsByKeycloakId(ADA_KEYCLOAK_ID)).isTrue();
        assertThat(accountRepository.findById(adaAccount.id())).isPresent();
    }

    @Test
    void refusesAnAccountOpenedWhileTheCustomerIsBeingClosed() {
        testData.openAccountFor(ADA_KEYCLOAK_ID, "Ada", "Lovelace");
        TransactionTemplate closing = new TransactionTemplate(transactionManager);

        // The closure joins this transaction, which stays open until the opening is blocked by its lock.
        CompletableFuture<Void> opening = closing.execute(closingStatus -> {
            customerService.close(ADA_KEYCLOAK_ID);
            CompletableFuture<Void> blockedOpening =
                    CompletableFuture.runAsync(() -> accountService.openAccount(ADA_KEYCLOAK_ID, "Savings"));
            await().until(() -> jdbcClient
                    .sql("SELECT EXISTS (SELECT 1 FROM pg_locks WHERE NOT granted)")
                    .query(Boolean.class)
                    .single());
            return blockedOpening;
        });

        assertThatThrownBy(opening::join).hasCauseInstanceOf(CustomerNotFoundException.class);
    }

    @Test
    void closesAnAccountThatWasBeingOpenedWhenTheClosureStarted() {
        testData.openAccountFor(ADA_KEYCLOAK_ID, "Ada", "Lovelace");
        TransactionTemplate opening = new TransactionTemplate(transactionManager);
        AtomicReference<CompletableFuture<Void>> closure = new AtomicReference<>();

        // The opening joins this transaction, which stays open until the closure is blocked by its lock.
        AccountResponse savingsAccount = opening.execute(openingStatus -> {
            AccountResponse account = accountService.openAccount(ADA_KEYCLOAK_ID, "Savings");
            closure.set(CompletableFuture.runAsync(() -> customerService.close(ADA_KEYCLOAK_ID)));
            await().until(() -> jdbcClient
                    .sql("SELECT EXISTS (SELECT 1 FROM pg_locks WHERE NOT granted)")
                    .query(Boolean.class)
                    .single());
            return account;
        });
        closure.get().join();

        assertThat(accountRepository.findById(savingsAccount.id()).orElseThrow().isClosed())
                .isTrue();
    }
}
