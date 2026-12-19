package io.github.soulflys02.springbank.account;

import static io.github.soulflys02.springbank.TestData.ADA_KEYCLOAK_ID;
import static io.github.soulflys02.springbank.TestData.BOB_KEYCLOAK_ID;
import static io.github.soulflys02.springbank.TestTokens.client;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestData.class})
class AccountControllerTransferTests {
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
    void canTransferMoneyToAnotherAccount() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("""
                            {
                                "amount": 100.00,
                                "toIban": "%s"
                            }
                            """.formatted(bobAccount.iban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(adaAccount.id().toString()))
                .andExpect(jsonPath("$.balance").value(0.00));

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.id()).with(client(BOB_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.00));
    }

    @Test
    void canNotTransferToUnknownIban() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("""
                            {
                                "amount": 10.00,
                                "toIban": "LU000000000000000000"
                            }
                            """)
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Beneficiary account not found."));
    }

    @Test
    void canNotTransferToAClosedAccount() throws Exception {
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        AccountResponse savingsAccount = accountService.openAccount(ADA_KEYCLOAK_ID, "Savings account");
        accountService.closeAccount(savingsAccount.id(), ADA_KEYCLOAK_ID);

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("""
                            {
                                "amount": 100.00,
                                "toIban": "%s"
                            }
                            """.formatted(savingsAccount.iban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Beneficiary account not found."));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.00));
    }

    @Test
    void canNotTransferToTheSameAccount() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("""
                            {
                                "amount": 10.00,
                                "toIban": "%s"
                            }
                            """.formatted(adaAccount.iban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Cannot transfer to the same account."));
    }

    @Test
    void canNotTransferMoreThanTheBalance() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("""
                            {
                                "amount": 100.00,
                                "toIban": "%s"
                            }
                            """.formatted(bobAccount.iban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Insufficient funds for the transfer."));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0.00));

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.id()).with(client(BOB_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0.00));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "0", "-10", "10.555"})
    void transferRejectsInvalidAmounts(String amount) throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("""
                            {
                                "amount": %s,
                                "toIban": "%s"
                            }
                            """.formatted(amount, bobAccount.iban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.amount").exists());
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "\"\"", "\"   \""})
    void transferRejectsBlankIban(String toIban) throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("""
                            {
                                "amount": 10.00,
                                "toIban": %s
                            }
                            """.formatted(toIban))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.toIban").exists());
    }

    @Test
    void transferRequiresAnIdempotencyKey() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "amount": 20.00,
                                "toIban": "%s"
                            }
                            """.formatted(bobAccount.iban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Required header 'Idempotency-Key' is not present."));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.00));
    }

    @Test
    void transferRejectsAnInvalidIdempotencyKey() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "not-a-uuid")
                        .content("""
                            {
                                "amount": 20.00,
                                "toIban": "%s"
                            }
                            """.formatted(bobAccount.iban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Failed to convert 'Idempotency-Key' with value: 'not-a-uuid'"));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.00));
    }

    @Test
    void replayedTransferIsDebitedOnlyOnce() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        MockHttpServletRequestBuilder adaSends20ToBob = post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", UUID.randomUUID())
                .content("""
                    {
                        "amount": 20.00,
                        "toIban": "%s"
                    }
                    """.formatted(bobAccount.iban()))
                .with(client(ADA_KEYCLOAK_ID));

        mockMvc.perform(adaSends20ToBob)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(80.00));

        // The client sends the same request again, for example after a timeout.
        mockMvc.perform(adaSends20ToBob)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(80.00));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(80.00));

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.id()).with(client(BOB_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(20.00));
    }

    @Test
    void transferWithAKeyAlreadyUsedForAnotherAmountIsRefused() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        UUID idempotencyKey = UUID.randomUUID();
        accountService.transfer(
                adaAccount.id(), ADA_KEYCLOAK_ID, bobAccount.iban(), new BigDecimal("20.00"), idempotencyKey);

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content("""
                            {
                                "amount": 30.00,
                                "toIban": "%s"
                            }
                            """.formatted(bobAccount.iban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail")
                        .value("Idempotency-Key already used by another request, which may have succeeded:"
                                + " check the account."));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(80.00));

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.id()).with(client(BOB_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(20.00));
    }

    @Test
    void canNotTransferFromOtherCustomersAccount() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(bobAccount.id(), BOB_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", bobAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("""
                            {
                                "amount": 100.00,
                                "toIban": "%s"
                            }
                            """.formatted(adaAccount.iban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.id()).with(client(BOB_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.00));
    }

    @Test
    void canNotTransferFromUnknownAccount() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("""
                            {
                                "amount": 10.00,
                                "toIban": "%s"
                            }
                            """.formatted(bobAccount.iban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));
    }

    @Test
    void onlyCustomerWithClientRoleCanTransfer() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("""
                            {
                                "amount": 10.00,
                                "toIban": "%s"
                            }
                            """.formatted(bobAccount.iban()))
                        .with(jwt()))
                .andExpect(status().isForbidden());
    }
}
