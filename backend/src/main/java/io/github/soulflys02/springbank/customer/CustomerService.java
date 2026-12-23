package io.github.soulflys02.springbank.customer;

import io.github.soulflys02.springbank.account.AccountService;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class CustomerService {
    private static final Logger log = LoggerFactory.getLogger(CustomerService.class);

    private final CustomerRepository customerRepository;
    private final AccountService accountService;
    private final KeycloakUsers keycloakUsers;
    private final TransactionTemplate transactionTemplate;

    public CustomerService(
            CustomerRepository customerRepository,
            AccountService accountService,
            KeycloakUsers keycloakUsers,
            TransactionTemplate transactionTemplate) {
        this.customerRepository = customerRepository;
        this.accountService = accountService;
        this.keycloakUsers = keycloakUsers;
        this.transactionTemplate = transactionTemplate;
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

    public void close(String keycloakId) {
        transactionTemplate.executeWithoutResult(status -> {
            Customer customer = customerRepository
                    .findWithLockByKeycloakId(keycloakId)
                    .orElseThrow(() -> new CustomerNotFoundException(keycloakId));
            // Already closed if Keycloak failed the first time: only the user is left to delete
            if (!customer.isClosed()) {
                accountService.closeAllAccounts(keycloakId);
                customer.close();
            }
        });

        // Outside the transaction, so that a slow Keycloak holds neither a connection nor a lock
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
