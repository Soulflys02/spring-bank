package io.github.soulflys02.springbank.account;

import static io.github.soulflys02.springbank.TestTokens.client;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.soulflys02.springbank.TestcontainersConfiguration;
import io.github.soulflys02.springbank.account.dto.AccountResponse;
import io.github.soulflys02.springbank.customer.Customer;
import io.github.soulflys02.springbank.customer.CustomerRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

    private AccountResponse adaAccount;

    @BeforeEach
    void setUp() {
        entryRepository.deleteAll();
        accountRepository.deleteAll();
        customerRepository.deleteAll();
        adaAccount = openAccountFor(ADA_KEYCLOAK_ID, "Ada", "Lovelace");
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
        openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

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
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"));
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("30.50"));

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
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"));
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("30.50"));

        mockMvc.perform(get("/api/v1/accounts/{id}", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(adaAccount.id().toString()))
                .andExpect(jsonPath("$.iban").value(adaAccount.iban()))
                .andExpect(jsonPath("$.balance").value(130.5));
    }

    @Test
    void canNotRetrieveOtherCustomersAccount() throws Exception {
        AccountResponse bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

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
    void depositCreditsTheAccount() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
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
    void canNotDepositOnOtherCustomersAccount() throws Exception {
        AccountResponse bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", bobAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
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
                        .content("{\"amount\": 100.50}")
                        .with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));
    }

    @Test
    void onlyCustomerWithClientRoleCanDeposit() throws Exception {
        mockMvc.perform(post("/api/v1/accounts/{id}/deposits", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 100.50}")
                        .with(jwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    void canTransferMoneyToAnotherAccount() throws Exception {
        AccountResponse bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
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
        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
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
        AccountResponse bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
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
        AccountResponse bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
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
        AccountResponse bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(bobAccount.id(), BOB_KEYCLOAK_ID, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", bobAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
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
        AccountResponse bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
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
        AccountResponse bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"));

        mockMvc.perform(post("/api/v1/accounts/{id}/transfers", adaAccount.id())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "amount": 10.00,
                                "toIban": "%s"
                            }
                            """.formatted(bobAccount.iban()))
                        .with(jwt()))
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
    void canRetrieveTheEntriesOfTheirAccount() throws Exception {
        AccountResponse bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"));
        accountService.transfer(adaAccount.id(), ADA_KEYCLOAK_ID, bobAccount.iban(), new BigDecimal("20.00"));

        mockMvc.perform(get("/api/v1/accounts/{id}/entries", adaAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$.content[0].amount").value(-20.00))
                .andExpect(jsonPath("$.content[0].counterpartyIban").value(bobAccount.iban()))
                .andExpect(jsonPath("$.content[1].type").value("DEPOSIT"))
                .andExpect(jsonPath("$.content[1].amount").value(100.00))
                .andExpect(jsonPath("$.content[1]", not(hasKey("counterpartyIban"))))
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
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("10.00"));
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("20.00"));
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("30.00"));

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
        AccountResponse bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(get("/api/v1/accounts/{id}/entries", bobAccount.id()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));
    }

    private AccountResponse openAccountFor(String keycloakId, String firstName, String lastName) {
        customerRepository.save(
                new Customer(keycloakId, firstName, lastName, "%s.%s@spring-bank.test".formatted(firstName, lastName)));
        return accountService.openAccount(keycloakId, "Current account");
    }
}
