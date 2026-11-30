package io.github.soulflys02.springbank.account;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.soulflys02.springbank.TestcontainersConfiguration;
import io.github.soulflys02.springbank.customer.Customer;
import io.github.soulflys02.springbank.customer.CustomerRepository;
import java.math.BigDecimal;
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
        Customer ada = customerRepository.save(
                new Customer(ADA_KEYCLOAK_ID, "Ada", "Lovelace", "Ada.Lovelace@spring-bank.test"));
        adaAccount = accountService.openAccount(ada);
    }

    @Test
    void storedBalanceIsTheSumOfTheEntries() {
        accountService.deposit(adaAccount.getId(), ADA_KEYCLOAK_ID, new BigDecimal("100.50"));
        accountService.deposit(adaAccount.getId(), ADA_KEYCLOAK_ID, new BigDecimal("30.25"));

        BigDecimal storedBalance =
                accountRepository.findById(adaAccount.getId()).orElseThrow().getBalance();
        BigDecimal sumOfEntries = jdbcClient
                .sql("SELECT SUM(amount) FROM entry WHERE account_id = ?")
                .param(adaAccount.getId())
                .query(BigDecimal.class)
                .single();

        assertThat(storedBalance).isEqualByComparingTo("130.75");
        assertThat(sumOfEntries).isEqualByComparingTo(storedBalance);
    }
}
