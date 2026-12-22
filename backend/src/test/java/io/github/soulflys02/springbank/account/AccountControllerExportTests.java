package io.github.soulflys02.springbank.account;

import static io.github.soulflys02.springbank.TestData.ADA_KEYCLOAK_ID;
import static io.github.soulflys02.springbank.TestData.BOB_KEYCLOAK_ID;
import static io.github.soulflys02.springbank.TestTokens.client;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.soulflys02.springbank.TestData;
import io.github.soulflys02.springbank.TestcontainersConfiguration;
import io.github.soulflys02.springbank.account.dto.AccountResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

/** The entries are inserted in SQL, because the application always dates them at the current time. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestData.class})
class AccountControllerExportTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestData testData;

    @Autowired
    private JdbcClient jdbcClient;

    private AccountResponse adaAccount;

    @BeforeEach
    void setUp() {
        testData.emptyTables();
        adaAccount = testData.openAccountFor(ADA_KEYCLOAK_ID, "Ada", "Lovelace");
    }

    @Test
    void exportsTheEntriesOfThePeriodWithTheBalanceAfterEachOne() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        jdbcClient
                .sql("""
                    INSERT INTO entry (id, account_id, type, amount, counterparty_iban, created_at) VALUES
                    (gen_random_uuid(), :ada, 'DEPOSIT', 1000.00, NULL, '2026-11-15 12:00 Europe/Luxembourg'),
                    (gen_random_uuid(), :bob, 'DEPOSIT', 7.00, NULL, '2026-11-15 12:00 Europe/Luxembourg'),
                    (gen_random_uuid(), :ada, 'DEPOSIT', 500.00, NULL, '2026-12-03 12:00 Europe/Luxembourg'),
                    (gen_random_uuid(), :ada, 'TRANSFER', -200.00, :bobIban, '2026-12-10 12:00 Europe/Luxembourg'),
                    (gen_random_uuid(), :bob, 'TRANSFER', 200.00, :adaIban, '2026-12-10 12:00 Europe/Luxembourg'),
                    (gen_random_uuid(), :ada, 'DEPOSIT', 50.00, NULL, '2027-01-02 12:00 Europe/Luxembourg')
                    """)
                .param("ada", adaAccount.id())
                .param("adaIban", adaAccount.iban())
                .param("bob", bobAccount.id())
                .param("bobIban", bobAccount.iban())
                .update();

        mockMvc.perform(get("/api/v1/accounts/{id}/entries/export", adaAccount.id())
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-31")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"entries.csv\""))
                .andExpect(content()
                        .string("Date;Type;Counterparty IBAN;Amount;Balance\r\n"
                                + "2026-12-03;DEPOSIT;;500.00;1500.00\r\n"
                                + "2026-12-10;TRANSFER;" + bobAccount.iban() + ";-200.00;1300.00\r\n"));
    }

    @Test
    void daysStartAndEndAtMidnightInLuxembourg() throws Exception {
        jdbcClient.sql("""
            INSERT INTO entry (id, account_id, type, amount, created_at) VALUES
            (gen_random_uuid(), :ada, 'DEPOSIT', 1.00, '2026-11-30 23:59:59 Europe/Luxembourg'),
            (gen_random_uuid(), :ada, 'DEPOSIT', 10.00, '2026-12-01 00:00 Europe/Luxembourg'),
            (gen_random_uuid(), :ada, 'DEPOSIT', 100.00, '2026-12-01 23:59:59.9 Europe/Luxembourg'),
            (gen_random_uuid(), :ada, 'DEPOSIT', 1000.00, '2026-12-02 00:00 Europe/Luxembourg')
            """).param("ada", adaAccount.id()).update();

        mockMvc.perform(get("/api/v1/accounts/{id}/entries/export", adaAccount.id())
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-01")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(content().string("""
                    Date;Type;Counterparty IBAN;Amount;Balance\r
                    2026-12-01;DEPOSIT;;10.00;11.00\r
                    2026-12-01;DEPOSIT;;100.00;111.00\r
                    """));
    }

    @Test
    void balanceStartsFromZeroWithoutEarlierEntries() throws Exception {
        jdbcClient.sql("""
            INSERT INTO entry (id, account_id, type, amount, created_at)
            VALUES (gen_random_uuid(), :ada, 'DEPOSIT', 10.00, '2026-12-01 12:00 Europe/Luxembourg')
            """).param("ada", adaAccount.id()).update();

        mockMvc.perform(get("/api/v1/accounts/{id}/entries/export", adaAccount.id())
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-31")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(content().string("""
                    Date;Type;Counterparty IBAN;Amount;Balance\r
                    2026-12-01;DEPOSIT;;10.00;10.00\r
                    """));
    }

    @Test
    void exportsOnlyTheHeaderWithoutEntriesInThePeriod() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/{id}/entries/export", adaAccount.id())
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-31")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(content().string("Date;Type;Counterparty IBAN;Amount;Balance\r\n"));
    }

    @Test
    void rejectsAPeriodThatEndsBeforeItStarts() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/{id}/entries/export", adaAccount.id())
                        .param("from", "2026-12-02")
                        .param("to", "2026-12-01")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid period: 'from' date is after 'to' date."));
    }

    @Test
    void canNotExportEntriesOfOtherCustomersAccount() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(get("/api/v1/accounts/{id}/entries/export", bobAccount.id())
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-31")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));
    }
}
