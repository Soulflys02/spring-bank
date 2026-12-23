package io.github.soulflys02.springbank.customer;

import io.github.soulflys02.springbank.account.AccountService;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {
    private static final Logger log = LoggerFactory.getLogger(CustomerService.class);

    private final CustomerRepository customerRepository;
    private final AccountService accountService;
    private final KeycloakUsers keycloakUsers;

    public CustomerService(
            CustomerRepository customerRepository, AccountService accountService, KeycloakUsers keycloakUsers) {
        this.customerRepository = customerRepository;
        this.accountService = accountService;
        this.keycloakUsers = keycloakUsers;
    }

    @Transactional
    public Customer getCurrentCustomer(String keycloakId, String firstName, String lastName, String email) {
        Customer customer = customerRepository
                .findByKeycloakIdAndClosedAtIsNull(keycloakId)
                .orElseThrow(() -> new CustomerNotFoundException(keycloakId));
        customer.updateProfile(firstName, lastName, email);
        return customer;
    }

    @Transactional
    public Customer create(String keycloakId, String firstName, String lastName, String email) {
        if (customerRepository.existsByKeycloakId(keycloakId)) {
            throw new CustomerAlreadyExistsException(keycloakId);
        }
        Customer customer = new Customer(keycloakId, firstName, lastName, email);
        customerRepository.save(customer);
        accountService.openAccount(keycloakId, "Current account");
        return customer;
    }

    @Transactional
    public void close(String keycloakId) {
        Customer customer = customerRepository
                .findWithLockByKeycloakIdAndClosedAtIsNull(keycloakId)
                .orElseThrow(() -> new CustomerNotFoundException(keycloakId));
        accountService.closeAllAccounts(keycloakId);
        customer.close();

        // Keycloak last, as it cannot be rolled back: the flush raises any database error before the user is deleted
        customerRepository.flush();
        keycloakUsers.delete(keycloakId);
    }

    @Transactional
    public void deleteAllClosedCustomers() {
        // The anti-money laundering law keeps the data for 5 years after the closure, then requires erasing it
        Instant limit = OffsetDateTime.now().minusYears(5).toInstant();
        List<Customer> customers = customerRepository.findAllByClosedAtBefore(limit);
        customers.forEach(customer -> {
            accountService.deleteAllAccounts(customer.getId());
            customerRepository.delete(customer);
        });

        log.info("Deleted {} customers closed before {}", customers.size(), limit);
    }
}
