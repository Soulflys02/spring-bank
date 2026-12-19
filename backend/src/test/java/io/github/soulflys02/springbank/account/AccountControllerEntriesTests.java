package io.github.soulflys02.springbank.account;

import static io.github.soulflys02.springbank.TestData.ADA_KEYCLOAK_ID;
import static io.github.soulflys02.springbank.TestData.BOB_KEYCLOAK_ID;
import static io.github.soulflys02.springbank.TestTokens.client;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.soulflys02.springbank.TestData;
import io.github.soulflys02.springbank.TestcontainersConfiguration;
import io.github.soulflys02.springbank.account.dto.AccountResponse;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestData.class})
class AccountControllerEntriesTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestData testData;

    @Autowired
    private AccountService accountService;

    private AccountResponse adaAccount;

    @BeforeEach
    void setUp() {
        testData.emptyTables();
        adaAccount = testData.openAccountFor(ADA_KEYCLOAK_ID, "Ada", "Lovelace");
    }

    @Test
    void canRetrieveTheEntriesOfTheirAccount() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        accountService.transfer(
                adaAccount.id(), ADA_KEYCLOAK_ID, bobAccount.iban(), new BigDecimal("20.00"), UUID.randomUUID());

        mockMvc.perform(get("/api/v1/accounts/{id}/entries", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$.content[0].amount").value(-20.00))
                .andExpect(jsonPath("$.content[0].counterpartyIban").value(bobAccount.iban()))
                .andExpect(jsonPath("$.content[1].type").value("DEPOSIT"))
                .andExpect(jsonPath("$.content[1].amount").value(100.00))
                .andExpect(jsonPath("$.content[1]").value(not(hasKey("counterpartyIban"))))
                .andExpect(jsonPath("$.page.totalElements").value(2));

        mockMvc.perform(get("/api/v1/accounts/{id}/entries", bobAccount.id()).with(client(BOB_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$.content[0].amount").value(20.00))
                .andExpect(jsonPath("$.content[0].counterpartyIban").value(adaAccount.iban()));
    }

    @Test
    void canPageThroughTheEntries() throws Exception {
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("10.00"), UUID.randomUUID());
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("20.00"), UUID.randomUUID());
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("30.00"), UUID.randomUUID());

        mockMvc.perform(get("/api/v1/accounts/{id}/entries", adaAccount.id())
                        .param("page", "1")
                        .param("size", "2")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].amount").value(10.00))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2));
    }

    @ParameterizedTest
    @CsvSource({"-1, 20, page", "0, 0, size", "0, 101, size"})
    void entriesRejectInvalidPageOrSize(String page, String size, String invalidParameter) throws Exception {
        mockMvc.perform(get("/api/v1/accounts/{id}/entries", adaAccount.id())
                        .param("page", page)
                        .param("size", size)
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors." + invalidParameter).exists());
    }

    @Test
    void canNotRetrieveEntriesOfOtherCustomersAccount() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(get("/api/v1/accounts/{id}/entries", bobAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));
    }
}
