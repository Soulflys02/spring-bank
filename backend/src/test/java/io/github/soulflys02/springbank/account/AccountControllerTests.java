package io.github.soulflys02.springbank.account;

import static io.github.soulflys02.springbank.TestData.ADA_KEYCLOAK_ID;
import static io.github.soulflys02.springbank.TestData.BOB_KEYCLOAK_ID;
import static io.github.soulflys02.springbank.TestTokens.client;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.soulflys02.springbank.TestData;
import io.github.soulflys02.springbank.TestcontainersConfiguration;
import io.github.soulflys02.springbank.account.dto.AccountResponse;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestData.class})
class AccountControllerTests {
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
    void listReturnsTheCustomersAccounts() throws Exception {
        mockMvc.perform(get("/api/v1/accounts").with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(adaAccount.id().toString()))
                .andExpect(jsonPath("$[0].iban").value(adaAccount.iban()));
    }

    @Test
    void listDoesNotReturnOtherCustomersAccounts() throws Exception {
        testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(get("/api/v1/accounts").with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].iban").value(adaAccount.iban()));
    }

    @Test
    void balanceIsZeroWithoutEntries() throws Exception {
        mockMvc.perform(get("/api/v1/accounts").with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].balance").value(0));
    }

    @Test
    void listShowsTheBalanceOfEachAccount() throws Exception {
        AccountResponse adaSecondAccount = accountService.openAccount(ADA_KEYCLOAK_ID, "Savings account");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("30.50"), UUID.randomUUID());

        mockMvc.perform(get("/api/v1/accounts").with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].iban").value(adaAccount.iban()))
                .andExpect(jsonPath("$[0].balance").value(130.5))
                .andExpect(jsonPath("$[1].iban").value(adaSecondAccount.iban()))
                .andExpect(jsonPath("$[1].balance").value(0));
    }

    @Test
    void retrieveOneAccount() throws Exception {
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("30.50"), UUID.randomUUID());

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(adaAccount.id().toString()))
                .andExpect(jsonPath("$.iban").value(adaAccount.iban()))
                .andExpect(jsonPath("$.balance").value(130.5));
    }

    @Test
    void canNotRetrieveOtherCustomersAccount() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));
    }

    @Test
    void canNotRetrieveUnknownAccount() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/{id}", UUID.randomUUID()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));
    }

    @Test
    void onlyCustomerWithClientRoleCanAccessTheAccounts() throws Exception {
        mockMvc.perform(get("/api/v1/accounts").with(jwt())).andExpect(status().isForbidden());
    }

    @Test
    void onlyCustomerWithClientRoleCanAccessTheAccount() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(jwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    void canOpenAnotherAccount() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Savings account"
                            }
                            """)
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Savings account"))
                .andExpect(jsonPath("$.iban").exists())
                .andExpect(jsonPath("$.balance").value(0))
                .andReturn();

        String id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        assertThat(result.getResponse().getHeader("Location")).endsWith("/api/v1/accounts/" + id);

        mockMvc.perform(get("/api/v1/accounts").with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].name").value("Savings account"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "\"\"", "\"   \"", "\"Name that is 31 characters long\""})
    void openAccountRejectsInvalidNames(String name) throws Exception {
        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": %s
                            }
                            """.formatted(name))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.name").exists());

        mockMvc.perform(get("/api/v1/accounts").with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void canNotOpenAccountBeforeBecomingACustomer() throws Exception {
        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Savings account"
                            }
                            """)
                        .with(client("new-user-keycloak-id")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Customer not found."));
    }

    @Test
    void onlyCustomerWithClientRoleCanOpenAccount() throws Exception {
        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Savings account"
                            }
                            """)
                        .with(jwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerRenamesTheirAccount() throws Exception {
        mockMvc.perform(patch("/api/v1/accounts/{id}", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Holidays"
                            }
                            """)
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(adaAccount.id().toString()))
                .andExpect(jsonPath("$.name").value("Holidays"));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Holidays"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "\"\"", "\"   \"", "\"Name that is 31 characters long\""})
    void renameRejectsInvalidNames(String name) throws Exception {
        mockMvc.perform(patch("/api/v1/accounts/{id}", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": %s
                            }
                            """.formatted(name))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.name").exists());

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(adaAccount.name()));
    }

    @Test
    void canNotRenameOtherCustomersAccount() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(patch("/api/v1/accounts/{id}", bobAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Holidays"
                            }
                            """)
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.id()).with(client(BOB_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(bobAccount.name()));
    }
}
