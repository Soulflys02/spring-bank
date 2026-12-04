package io.github.soulflys02.springbank.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.soulflys02.springbank.TestcontainersConfiguration;
import io.github.soulflys02.springbank.account.exception.InsufficientFundsException;
import io.github.soulflys02.springbank.customer.Customer;
import io.github.soulflys02.springbank.customer.CustomerRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AccountServiceTests {
    private static final String ADA_KEYCLOAK_ID = "ada-keycloak-id";
    private static final String BOB_KEYCLOAK_ID = "bob-keycloak-id";

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private EntryRepository entryRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private JdbcClient jdbcClient;

    private Account adaAccount;

    @BeforeEach
    void setUp() {
        entryRepository.deleteAll();
        accountRepository.deleteAll();
        customerRepository.deleteAll();
        adaAccount = openAccountFor(ADA_KEYCLOAK_ID, "Ada", "Lovelace");
    }

    @Test
    void storedBalanceIsTheSumOfTheEntries() {
        accountService.deposit(adaAccount.getId(), ADA_KEYCLOAK_ID, new BigDecimal("100.50"));
        accountService.deposit(adaAccount.getId(), ADA_KEYCLOAK_ID, new BigDecimal("30.25"));

        assertThat(storedBalance(adaAccount.getId())).isEqualByComparingTo("130.75");
        assertThat(sumOfEntries(adaAccount.getId())).isEqualByComparingTo(storedBalance(adaAccount.getId()));
    }

    @Test
    void transferKeepsBothBalancesEqualToTheSumOfTheirEntries() {
        Account bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.getId(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"));

        accountService.transfer(adaAccount.getId(), ADA_KEYCLOAK_ID, bobAccount.getIban(), new BigDecimal("30.25"));

        assertThat(storedBalance(adaAccount.getId())).isEqualByComparingTo("69.75");
        assertThat(sumOfEntries(adaAccount.getId())).isEqualByComparingTo(storedBalance(adaAccount.getId()));
        assertThat(storedBalance(bobAccount.getId())).isEqualByComparingTo("30.25");
        assertThat(sumOfEntries(bobAccount.getId())).isEqualByComparingTo(storedBalance(bobAccount.getId()));
    }

    @Test
    void refusedTransferCreatesNoEntry() {
        Account bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.getId(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"));

        assertThatThrownBy(() -> accountService.transfer(
                        adaAccount.getId(), ADA_KEYCLOAK_ID, bobAccount.getIban(), new BigDecimal("100.01")))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(entryRepository.count()).isEqualTo(1);
        assertThat(storedBalance(adaAccount.getId())).isEqualByComparingTo("100.00");
        assertThat(storedBalance(bobAccount.getId())).isEqualByComparingTo("0");
    }

    private Account openAccountFor(String keycloakId, String firstName, String lastName) {
        Customer customer = customerRepository.save(
                new Customer(keycloakId, firstName, lastName, "%s.%s@spring-bank.test".formatted(firstName, lastName)));
        return accountService.openAccount(customer);
    }

    private BigDecimal storedBalance(UUID accountId) {
        return accountRepository.findById(accountId).orElseThrow().getBalance();
    }

    private BigDecimal sumOfEntries(UUID accountId) {
        return jdbcClient
                .sql("SELECT COALESCE(SUM(amount), 0) FROM entry WHERE account_id = ?")
                .param(accountId)
                .query(BigDecimal.class)
                .single();
    }
}
