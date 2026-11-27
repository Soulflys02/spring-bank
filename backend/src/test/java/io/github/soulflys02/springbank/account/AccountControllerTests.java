package io.github.soulflys02.springbank.account;

import static io.github.soulflys02.springbank.TestTokens.client;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import io.github.soulflys02.springbank.TestcontainersConfiguration;
import io.github.soulflys02.springbank.customer.Customer;
import io.github.soulflys02.springbank.customer.CustomerRepository;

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
    void balanceIsTheSumOfTheEntries() throws Exception {
        Account adaSecondAccount = accountService.openAccount(ada);
        entryRepository.save(new Entry(adaAccount, new BigDecimal("100.00")));
        entryRepository.save(new Entry(adaAccount, new BigDecimal("-30.50")));

        mockMvc.perform(get("/api/v1/accounts").with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].iban").value(adaAccount.getIban()))
                .andExpect(jsonPath("$[0].balance").value(69.5))
                .andExpect(jsonPath("$[1].iban").value(adaSecondAccount.getIban()))
                .andExpect(jsonPath("$[1].balance").value(0));
    }

    @Test
    void retrieveOneAccount() throws Exception {
        entryRepository.save(new Entry(adaAccount, new BigDecimal("100.00")));
        entryRepository.save(new Entry(adaAccount, new BigDecimal("-30.50")));

        mockMvc.perform(get("/api/v1/accounts/" + adaAccount.getId()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(adaAccount.getId().toString()))
                .andExpect(jsonPath("$.iban").value(adaAccount.getIban()))
                .andExpect(jsonPath("$.balance").value(69.5));
    }

    @Test
    void canNotRetrieveOtherCustomersAccount() throws Exception {
        Account bobAccount = openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");

        mockMvc.perform(get("/api/v1/accounts/" + bobAccount.getId()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));
    }

    @Test
    void canNotRetrieveUnknownAccount() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/" + UUID.randomUUID()).with(client(ADA_KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account not found."));
    }

    @Test
    void onlyCustomerWithClientRoleCanAccessTheAccounts() throws Exception {
        mockMvc.perform(get("/api/v1/accounts").with(jwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyCustomerWithClientRoleCanAccessTheAccount() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/" + adaAccount.getId()).with(jwt()))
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
