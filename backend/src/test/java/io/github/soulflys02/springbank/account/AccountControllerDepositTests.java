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
class AccountControllerDepositTests {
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
    void depositCreditsTheAccount() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("{\"amount\": 100.50}")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(adaAccount.id().toString()))
                .andExpect(jsonPath("$.balance").value(100.50));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.50));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "0", "-10", "10.555"})
    void depositRejectsInvalidAmounts(String amount) throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("{\"amount\": " + amount + "}")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.amount").exists());

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0));
    }

    @Test
    void depositRequiresAnIdempotencyKey() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 100.00}")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Required header 'Idempotency-Key' is not present."));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0));
    }

    @Test
    void depositRejectsAnInvalidIdempotencyKey() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", "not-a-uuid")
                        .content("{\"amount\": 100.00}")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Failed to convert 'Idempotency-Key' with value: 'not-a-uuid'"));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0));
    }

    @Test
    void replayedDepositIsCreditedOnlyOnce() throws Exception {
        MockHttpServletRequestBuilder adaDeposits100 = post("/api/v1/accounts/{id}/deposits", adaAccount.id())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", UUID.randomUUID())
                .content("{\"amount\": 100.00}")
                .with(client(ADA_KEYCLOAK_ID));

        mockMvc.perform(adaDeposits100)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.00));

        // The client sends the same request again, for example after a timeout.
        mockMvc.perform(adaDeposits100)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.00));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.00));
    }

    @Test
    void depositWithAKeyAlreadyUsedForAnotherAmountIsRefused() throws Exception {
        UUID idempotencyKey = UUID.randomUUID();
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), idempotencyKey);

        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", idempotencyKey)
                        .content("{\"amount\": 50.00}")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail")
                        .value("Idempotency-Key already used by another request, which may have succeeded:"
                                + " check the account."));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.00));
    }

    @Test
    void canNotDepositOnOtherCustomersAccount() throws Exception {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", bobAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("{\"amount\": 100.50}")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.id()).with(client(BOB_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0));
    }

    @Test
    void canNotDepositOnUnknownAccount() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("{\"amount\": 100.50}")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));
    }

    @Test
    void onlyCustomerWithClientRoleCanDeposit() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID())
                        .content("{\"amount\": 100.50}")
                        .with(jwt()))
                .andExpect(status().isForbidden());
    }
}
