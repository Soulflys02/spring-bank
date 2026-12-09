package io.github.soulflys02.springbank;

import io.github.soulflys02.springbank.account.AccountRepository;
import io.github.soulflys02.springbank.account.AccountService;
import io.github.soulflys02.springbank.account.EntryRepository;
import io.github.soulflys02.springbank.account.dto.AccountResponse;
import io.github.soulflys02.springbank.customer.Customer;
import io.github.soulflys02.springbank.customer.CustomerRepository;
import org.springframework.boot.test.context.TestComponent;

@TestComponent
public class TestData {
    public static final String ADA_KEYCLOAK_ID = "ada-keycloak-id";
    public static final String BOB_KEYCLOAK_ID = "bob-keycloak-id";

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final EntryRepository entryRepository;
    private final AccountService accountService;

    TestData(
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            EntryRepository entryRepository,
            AccountService accountService) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.entryRepository = entryRepository;
        this.accountService = accountService;
    }

    public void emptyTables() {
        entryRepository.deleteAll();
        accountRepository.deleteAll();
        customerRepository.deleteAll();
    }

    public AccountResponse openAccountFor(String keycloakId, String firstName, String lastName) {
        customerRepository.save(
                new Customer(keycloakId, firstName, lastName, "%s.%s@spring-bank.test".formatted(firstName, lastName)));
        return accountService.openAccount(keycloakId, "Current account");
    }
}
