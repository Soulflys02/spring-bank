package io.github.soulflys02.springbank.account;

import static io.github.soulflys02.springbank.TestTokens.client;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.soulflys02.springbank.TestcontainersConfiguration;
import io.github.soulflys02.springbank.customer.Customer;
import io.github.soulflys02.springbank.customer.CustomerRepository;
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

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AccountControllerTests {
    private static final String ADA_KEYCLOAK_ID = "ada-keycloak-id";
    private static final String BOB_KEYCLOAK_ID = "bob-keycloak-id";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private EntryRepository entryRepository;

    @Autowired
    private AccountService accountService;

    private Customer ada;
    private Account adaAccount;

    @BeforeEach
    void setUp() {
        entryRepository.deleteAll();
        accountRepository.deleteAll();
        customerRepository.deleteAll();
        ada = saveCustomer(ADA_KEYCLOAK_ID, "Ada", "Lovelace");
        adaAccount = accountService.openAccount(ada);
    }

    @Test
    void listReturnsTheCustomersAccounts() throws Exception {
        mockMvc.perform(get("/api/v1/accounts").with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(adaAccount.getId().toString()))
                .andExpect(jsonPath("$[0].iban").value(adaAccount.getIban()));
    }

    @Test
    void listDoesNotReturnOtherCustomersAccounts() throws Exception {
        openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(get("/api/v1/accounts").with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].iban").value(adaAccount.getIban()));
    }

    @Test
    void balanceIsZeroWithoutEntries() throws Exception {
        mockMvc.perform(get("/api/v1/accounts").with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].balance").value(0));
    }

    @Test
    void listShowsTheBalanceOfEachAccount() throws Exception {
        Account adaSecondAccount = accountService.openAccount(ada);
        accountService.deposit(adaAccount.getId(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"));
        accountService.deposit(adaAccount.getId(), ADA_KEYCLOAK_ID, new BigDecimal("30.50"));

        mockMvc.perform(get("/api/v1/accounts").with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].iban").value(adaAccount.getIban()))
                .andExpect(jsonPath("$[0].balance").value(130.5))
                .andExpect(jsonPath("$[1].iban").value(adaSecondAccount.getIban()))
                .andExpect(jsonPath("$[1].balance").value(0));
    }

    @Test
    void retrieveOneAccount() throws Exception {
        accountService.deposit(adaAccount.getId(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"));
        accountService.deposit(adaAccount.getId(), ADA_KEYCLOAK_ID, new BigDecimal("30.50"));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.getId()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(adaAccount.getId().toString()))
                .andExpect(jsonPath("$.iban").value(adaAccount.getIban()))
                .andExpect(jsonPath("$.balance").value(130.5));
    }

    @Test
    void canNotRetrieveOtherCustomersAccount() throws Exception {
        Account bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.getId()).with(client(ADA_KEYCLOAK_ID)))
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
        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.getId()).with(jwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    void depositCreditsTheAccount() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", adaAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 100.50}")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(adaAccount.getId().toString()))
                .andExpect(jsonPath("$.balance").value(100.50));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.getId()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.50));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "0", "-10", "10.555"})
    void depositRejectsInvalidAmounts(String amount) throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", adaAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": " + amount + "}")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.amount").exists());

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.getId()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0));
    }

    @Test
    void canNotDepositOnOtherCustomersAccount() throws Exception {
        Account bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", bobAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 100.50}")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.getId()).with(client(BOB_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0));
    }

    @Test
    void canNotDepositOnUnknownAccount() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 100.50}")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));
    }

    @Test
    void onlyCustomerWithClientRoleCanDeposit() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", adaAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 100.50}")
                        .with(jwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    void canTransferMoneyToAnotherAccount() throws Exception {
        Account bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.getId(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "amount": 100.00,
                                "toIban": "%s"
                            }
                            """.formatted(bobAccount.getIban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(adaAccount.getId().toString()))
                .andExpect(jsonPath("$.balance").value(0.00));

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.getId()).with(client(BOB_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.00));
    }

    @Test
    void canNotTransferToUnknownIban() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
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
    void canNotTransferToTheSameAccount() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "amount": 10.00,
                                "toIban": "%s"
                            }
                            """.formatted(adaAccount.getIban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Cannot transfer to the same account."));
    }

    @Test
    void canNotTransferMoreThanTheBalance() throws Exception {
        Account bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "amount": 100.00,
                                "toIban": "%s"
                            }
                            """.formatted(bobAccount.getIban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Insufficient funds for the transfer."));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.getId()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0.00));

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.getId()).with(client(BOB_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0.00));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "0", "-10", "10.555"})
    void transferRejectsInvalidAmounts(String amount) throws Exception {
        Account bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "amount": %s,
                                "toIban": "%s"
                            }
                            """.formatted(amount, bobAccount.getIban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.amount").exists());
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "\"\"", "\"   \""})
    void transferRejectsBlankIban(String toIban) throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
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
    void canNotTransferFromOtherCustomersAccount() throws Exception {
        Account bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(bobAccount.getId(), BOB_KEYCLOAK_ID, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", bobAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "amount": 100.00,
                                "toIban": "%s"
                            }
                            """.formatted(adaAccount.getIban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));

        mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount.getId()).with(client(BOB_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.00));
    }

    @Test
    void canNotTransferFromUnknownAccount() throws Exception {
        Account bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "amount": 10.00,
                                "toIban": "%s"
                            }
                            """.formatted(bobAccount.getIban()))
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));
    }

    @Test
    void onlyCustomerWithClientRoleCanTransfer() throws Exception {
        Account bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.getId(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "amount": 10.00,
                                "toIban": "%s"
                            }
                            """.formatted(bobAccount.getIban()))
                        .with(jwt()))
                .andExpect(status().isForbidden());
    }

    private Customer saveCustomer(String keycloakId, String firstName, String lastName) {
        return customerRepository.save(
                new Customer(keycloakId, firstName, lastName, "%s.%s@spring-bank.test".formatted(firstName, lastName)));
    }

    private Account openAccountFor(String keycloakId, String firstName, String lastName) {
        return accountService.openAccount(saveCustomer(keycloakId, firstName, lastName));
    }
}
