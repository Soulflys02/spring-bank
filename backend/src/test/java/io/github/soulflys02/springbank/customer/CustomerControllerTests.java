package io.github.soulflys02.springbank.customer;

import static io.github.soulflys02.springbank.TestData.BOB_KEYCLOAK_ID;
import static io.github.soulflys02.springbank.TestTokens.client;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.soulflys02.springbank.TestData;
import io.github.soulflys02.springbank.TestcontainersConfiguration;
import io.github.soulflys02.springbank.account.Account;
import io.github.soulflys02.springbank.account.AccountRepository;
import io.github.soulflys02.springbank.account.AccountService;
import io.github.soulflys02.springbank.account.EntryRepository;
import io.github.soulflys02.springbank.account.dto.AccountResponse;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestData.class})
class CustomerControllerTests {
    private static final String KEYCLOAK_ID = "3f1c2a9e-5b7d-4c8e-9a10-2b3c4d5e6f70";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AccountService accountService;

    @Autowired
    private EntryRepository entryRepository;

    @Autowired
    private TestData testData;

    @Autowired
    private JdbcClient jdbcClient;

    @MockitoBean
    private KeycloakUsers keycloakUsers;

    @BeforeEach
    void emptyTables() {
        testData.emptyTables();
    }

    @Test
    void createsTheCustomerAndTheirAccountFromTheToken() throws Exception {
        mockMvc.perform(post("/api/v1/customers").with(client(KEYCLOAK_ID, "Ada", "Lovelace")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/customers/me")))
                .andExpect(jsonPath("$.firstName").value("Ada"))
                .andExpect(jsonPath("$.lastName").value("Lovelace"))
                .andExpect(jsonPath("$.email").value("Ada.Lovelace@spring-bank.test"));

        assertThat(customerRepository.findByKeycloakIdAndClosedAtIsNull(KEYCLOAK_ID))
                .isPresent();
        assertThat(customerRepository.count()).isEqualTo(1);
        assertThat(accountRepository.count()).isEqualTo(1);

        Account account = accountRepository.findAll().getFirst();
        assertThat(account.getIban()).matches("LU\\d{2}999\\d{13}");
        assertThat(account.getName()).isEqualTo("Current account");
    }

    @Test
    void secondCreationReturnsConflictWithoutDuplicates() throws Exception {
        mockMvc.perform(post("/api/v1/customers").with(client(KEYCLOAK_ID, "Ada", "Lovelace")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/customers").with(client(KEYCLOAK_ID, "Ada", "Lovelace")))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        assertThat(customerRepository.count()).isEqualTo(1);
        assertThat(accountRepository.count()).isEqualTo(1);
    }

    @Test
    void meReturnsNotFoundBeforeCreation() throws Exception {
        mockMvc.perform(get("/api/v1/customers/me").with(client(KEYCLOAK_ID, "Ada", "Lovelace")))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void meReturnsTheProfileAfterCreation() throws Exception {
        mockMvc.perform(post("/api/v1/customers").with(client(KEYCLOAK_ID, "Ada", "Lovelace")));

        mockMvc.perform(get("/api/v1/customers/me").with(client(KEYCLOAK_ID, "Ada", "Lovelace")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ada"))
                .andExpect(jsonPath("$.lastName").value("Lovelace"))
                .andExpect(jsonPath("$.email").value("Ada.Lovelace@spring-bank.test"));
    }

    @Test
    void meUpdatesTheProfileWhenTheTokenChanged() throws Exception {
        mockMvc.perform(post("/api/v1/customers").with(client(KEYCLOAK_ID, "Ada", "Lovelace")));

        mockMvc.perform(get("/api/v1/customers/me").with(client(KEYCLOAK_ID, "Ada", "King")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("King"));

        assertThat(customerRepository.findByKeycloakIdAndClosedAtIsNull(KEYCLOAK_ID))
                .hasValueSatisfying(
                        customer -> assertThat(customer.getLastName()).isEqualTo("King"));
    }

    @Test
    void customersEndpointsRequireTheClientRole() throws Exception {
        mockMvc.perform(post("/api/v1/customers").with(jwt())).andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/customers/me").with(jwt())).andExpect(status().isForbidden());
    }

    @Test
    void closesTheCustomerAndAllTheirAccountsButKeepsTheirData() throws Exception {
        AccountResponse currentAccount = testData.openAccountFor(KEYCLOAK_ID, "Ada", "Lovelace");
        accountService.openAccount(KEYCLOAK_ID, "Savings account");
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Martin");
        accountService.deposit(currentAccount.id(), KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        accountService.transfer(
                currentAccount.id(), KEYCLOAK_ID, bobAccount.iban(), new BigDecimal("100.00"), UUID.randomUUID());

        mockMvc.perform(delete("/api/v1/customers/me").with(client(KEYCLOAK_ID)))
                .andExpect(status().isNoContent());

        assertThat(customerRepository.findByKeycloakIdAndClosedAtIsNull(KEYCLOAK_ID))
                .isEmpty();
        assertThat(customerRepository.existsByKeycloakId(KEYCLOAK_ID)).isTrue();
        assertThat(accountRepository.findAllByCustomerKeycloakIdAndClosedAtIsNullOrderByCreatedAtAscIdAsc(KEYCLOAK_ID))
                .isEmpty();
        assertThat(accountRepository.count()).isEqualTo(3);
        assertThat(entryRepository.findAllByAccountIdOrderByCreatedAtDescIdDesc(
                        currentAccount.id(), Pageable.unpaged()))
                .hasSize(2);
        verify(keycloakUsers).delete(KEYCLOAK_ID);
    }

    @Test
    void closesNothingWhenAnAccountStillHasMoney() throws Exception {
        testData.openAccountFor(KEYCLOAK_ID, "Ada", "Lovelace");
        AccountResponse savingsAccount = accountService.openAccount(KEYCLOAK_ID, "Savings account");
        accountService.deposit(savingsAccount.id(), KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());

        mockMvc.perform(delete("/api/v1/customers/me").with(client(KEYCLOAK_ID)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Cannot close an account whose balance is not zero."));

        assertThat(customerRepository.findByKeycloakIdAndClosedAtIsNull(KEYCLOAK_ID))
                .isPresent();
        assertThat(accountRepository.findAllByCustomerKeycloakIdAndClosedAtIsNullOrderByCreatedAtAscIdAsc(KEYCLOAK_ID))
                .hasSize(2);
        verify(keycloakUsers, never()).delete(KEYCLOAK_ID);
    }

    @Test
    void closedCustomerIsNotFoundWithTheirStillValidToken() throws Exception {
        testData.openAccountFor(KEYCLOAK_ID, "Ada", "Lovelace");
        mockMvc.perform(delete("/api/v1/customers/me").with(client(KEYCLOAK_ID)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/customers/me").with(client(KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Customer not found."));
        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Savings account"
                            }
                            """)
                        .with(client(KEYCLOAK_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Customer not found."));
    }

    @Test
    void closureCanBeRetriedWhenKeycloakFails() throws Exception {
        testData.openAccountFor(KEYCLOAK_ID, "Ada", "Lovelace");
        doThrow(new ResourceAccessException("Keycloak is down"))
                .doNothing()
                .when(keycloakUsers)
                .delete(KEYCLOAK_ID);

        mockMvc.perform(delete("/api/v1/customers/me").with(client(KEYCLOAK_ID)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred."));
        assertThat(customerRepository.findByKeycloakIdAndClosedAtIsNull(KEYCLOAK_ID))
                .isEmpty();
        OffsetDateTime closedAt = jdbcClient
                .sql("SELECT closed_at FROM customer")
                .query(OffsetDateTime.class)
                .single();

        mockMvc.perform(delete("/api/v1/customers/me").with(client(KEYCLOAK_ID)))
                .andExpect(status().isNoContent());
        verify(keycloakUsers, times(2)).delete(KEYCLOAK_ID);
        assertThat(jdbcClient
                        .sql("SELECT closed_at FROM customer")
                        .query(OffsetDateTime.class)
                        .single())
                .isEqualTo(closedAt);
    }
}
