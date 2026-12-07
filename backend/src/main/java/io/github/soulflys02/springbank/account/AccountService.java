package io.github.soulflys02.springbank.account;

import io.github.soulflys02.springbank.account.dto.AccountResponse;
import io.github.soulflys02.springbank.account.exception.AccountNotFoundException;
import io.github.soulflys02.springbank.account.exception.BeneficiaryNotFoundException;
import io.github.soulflys02.springbank.account.exception.SameAccountTransferException;
import io.github.soulflys02.springbank.customer.Customer;
import io.github.soulflys02.springbank.customer.CustomerNotFoundException;
import io.github.soulflys02.springbank.customer.CustomerRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
    private static final String BANK_CODE = "999";

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final EntryRepository entryRepository;

    public AccountService(
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            EntryRepository entryRepository) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.entryRepository = entryRepository;
    }

    @Transactional
    public AccountResponse openAccount(String keycloakId, String name) {
        Customer customer = customerRepository
                .findByKeycloakId(keycloakId)
                .orElseThrow(() -> new CustomerNotFoundException(keycloakId));
        String iban = IbanGenerator.generate(BANK_CODE, accountRepository.nextAccountNumber());
        return AccountResponse.from(accountRepository.save(new Account(customer, name, iban)));
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccounts(String keycloakId) {
        return accountRepository.findAllByCustomerKeycloakIdOrderByCreatedAt(keycloakId).stream()
                .map(AccountResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(UUID id, String keycloakId) {
        return accountRepository
                .findByIdAndCustomerKeycloakId(id, keycloakId)
                .map(AccountResponse::from)
                .orElseThrow(() -> new AccountNotFoundException(id));
    }

    @Transactional
    public AccountResponse deposit(UUID id, String keycloakId, BigDecimal amount) {
        Account account = accountRepository
                .findByIdAndCustomerKeycloakId(id, keycloakId)
                .orElseThrow(() -> new AccountNotFoundException(id));
        account.credit(amount);
        entryRepository.save(new Entry(account, amount));
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse transfer(UUID id, String keycloakId, String toIban, BigDecimal amount) {
        Account fromAccount = accountRepository
                .findByIdAndCustomerKeycloakId(id, keycloakId)
                .orElseThrow(() -> new AccountNotFoundException(id));
        Account toAccount =
                accountRepository.findByIban(toIban).orElseThrow(() -> new BeneficiaryNotFoundException(toIban));

        if (fromAccount.getId().equals(toAccount.getId())) {
            throw new SameAccountTransferException(id);
        }

        fromAccount.debit(amount);
        toAccount.credit(amount);

        entryRepository.save(new Entry(fromAccount, amount.negate()));
        entryRepository.save(new Entry(toAccount, amount));

        return AccountResponse.from(fromAccount);
    }
}
