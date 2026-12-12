package io.github.soulflys02.springbank.account;

import io.github.soulflys02.springbank.account.dto.AccountResponse;
import io.github.soulflys02.springbank.account.dto.EntryResponse;
import io.github.soulflys02.springbank.account.exception.AccountNotFoundException;
import io.github.soulflys02.springbank.account.exception.BeneficiaryNotFoundException;
import io.github.soulflys02.springbank.account.exception.SameAccountTransferException;
import io.github.soulflys02.springbank.customer.Customer;
import io.github.soulflys02.springbank.customer.CustomerNotFoundException;
import io.github.soulflys02.springbank.customer.CustomerRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
    public Page<EntryResponse> getEntries(UUID accountId, String keycloakId, Pageable pageable) {
        if (!accountRepository.existsByIdAndCustomerKeycloakId(accountId, keycloakId)) {
            throw new AccountNotFoundException(accountId);
        }

        return entryRepository
                .findAllByAccountIdOrderByCreatedAtDescIdDesc(accountId, pageable)
                .map(EntryResponse::from);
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
                .findWithLockByIdAndCustomerKeycloakId(id, keycloakId)
                .orElseThrow(() -> new AccountNotFoundException(id));
        account.credit(amount);
        entryRepository.save(Entry.deposit(account, amount));
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse transfer(UUID id, String keycloakId, String toIban, BigDecimal amount) {
        if (!accountRepository.existsByIdAndCustomerKeycloakId(id, keycloakId)) {
            throw new AccountNotFoundException(id);
        }

        UUID toId = accountRepository.findIdByIban(toIban).orElseThrow(() -> new BeneficiaryNotFoundException(toIban));

        if (id.equals(toId)) {
            throw new SameAccountTransferException(id);
        }

        // Always lock the smaller id first: a transfer A->B and a transfer B->A at the same time cannot deadlock.
        Account fromAccount;
        Account toAccount;
        if (id.compareTo(toId) < 0) {
            fromAccount = accountRepository.findWithLockById(id);
            toAccount = accountRepository.findWithLockById(toId);
        } else {
            toAccount = accountRepository.findWithLockById(toId);
            fromAccount = accountRepository.findWithLockById(id);
        }

        fromAccount.debit(amount);
        toAccount.credit(amount);

        entryRepository.save(Entry.transferOut(fromAccount, amount, toAccount.getIban()));
        entryRepository.save(Entry.transferIn(toAccount, amount, fromAccount.getIban()));

        return AccountResponse.from(fromAccount);
    }
}
