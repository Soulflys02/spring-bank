package io.github.soulflys02.springbank.account;

import io.github.soulflys02.springbank.account.dto.AccountResponse;
import io.github.soulflys02.springbank.account.dto.EntryResponse;
import io.github.soulflys02.springbank.account.exception.AccountNotFoundException;
import io.github.soulflys02.springbank.account.exception.BeneficiaryNotFoundException;
import io.github.soulflys02.springbank.account.exception.IdempotencyKeyAlreadyUsedException;
import io.github.soulflys02.springbank.account.exception.InvalidPeriodException;
import io.github.soulflys02.springbank.account.exception.LastAccountException;
import io.github.soulflys02.springbank.account.exception.SameAccountTransferException;
import io.github.soulflys02.springbank.customer.Customer;
import io.github.soulflys02.springbank.customer.CustomerNotFoundException;
import io.github.soulflys02.springbank.customer.CustomerRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
    private static final String BANK_CODE = "999";
    private static final ZoneId ZONE = ZoneId.of("Europe/Luxembourg");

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
                .findWithLockByKeycloakIdAndClosedAtIsNull(keycloakId)
                .orElseThrow(() -> new CustomerNotFoundException(keycloakId));
        String iban = IbanGenerator.generate(BANK_CODE, accountRepository.nextAccountNumber());
        return AccountResponse.from(accountRepository.save(new Account(customer, name, iban)));
    }

    @Transactional
    public void closeAccount(UUID id, String keycloakId) {
        List<Account> accounts =
                accountRepository.findAllWithLockByCustomerKeycloakIdAndClosedAtIsNullOrderById(keycloakId);

        Account account = accounts.stream()
                .filter(a -> a.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new AccountNotFoundException(id));

        if (accounts.size() == 1) {
            throw new LastAccountException(id);
        }

        account.close();
    }

    @Transactional
    public void closeAllAccounts(String keycloakId) {
        List<Account> accounts =
                accountRepository.findAllWithLockByCustomerKeycloakIdAndClosedAtIsNullOrderById(keycloakId);

        for (Account account : accounts) {
            account.close();
        }
    }

    @Transactional
    public void deleteAllAccounts(UUID customerId) {
        entryRepository.deleteAllByAccountCustomerId(customerId);
        accountRepository.deleteAllByCustomerId(customerId);
    }

    @Transactional
    public AccountResponse renameAccount(UUID id, String keycloakId, String name) {
        Account account = accountRepository
                .findByIdAndCustomerKeycloakIdAndClosedAtIsNull(id, keycloakId)
                .orElseThrow(() -> new AccountNotFoundException(id));
        account.setName(name);
        return AccountResponse.from(account);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccounts(String keycloakId) {
        return accountRepository
                .findAllByCustomerKeycloakIdAndClosedAtIsNullOrderByCreatedAtAscIdAsc(keycloakId)
                .stream()
                .map(AccountResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<EntryResponse> getEntries(UUID accountId, String keycloakId, Pageable pageable) {
        if (!accountRepository.existsByIdAndCustomerKeycloakIdAndClosedAtIsNull(accountId, keycloakId)) {
            throw new AccountNotFoundException(accountId);
        }

        return entryRepository
                .findAllByAccountIdOrderByCreatedAtDescIdDesc(accountId, pageable)
                .map(EntryResponse::from);
    }

    @Transactional(readOnly = true)
    public String exportEntries(UUID accountId, String keycloakId, LocalDate from, LocalDate to) {
        if (!accountRepository.existsByIdAndCustomerKeycloakIdAndClosedAtIsNull(accountId, keycloakId)) {
            throw new AccountNotFoundException(accountId);
        }

        if (from.isAfter(to)) {
            throw new InvalidPeriodException(from, to);
        }

        Instant start = from.atStartOfDay(ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(ZONE).toInstant();
        BigDecimal balance = entryRepository.sumAmountBefore(accountId, start);
        List<Entry> entries = entryRepository.findAllInPeriod(accountId, start, end);

        StringBuilder csv = new StringBuilder("Date;Type;Counterparty IBAN;Amount;Balance\r\n");

        for (Entry entry : entries) {
            balance = balance.add(entry.getAmount());
            csv.append(entry.getCreatedAt().atZone(ZONE).toLocalDate())
                    .append(";")
                    .append(entry.getType())
                    .append(";")
                    .append(Objects.requireNonNullElse(entry.getCounterpartyIban(), ""))
                    .append(";")
                    .append(entry.getAmount())
                    .append(";")
                    .append(balance)
                    .append("\r\n");
        }

        return csv.toString();
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(UUID id, String keycloakId) {
        return accountRepository
                .findByIdAndCustomerKeycloakIdAndClosedAtIsNull(id, keycloakId)
                .map(AccountResponse::from)
                .orElseThrow(() -> new AccountNotFoundException(id));
    }

    @Transactional
    public AccountResponse deposit(UUID id, String keycloakId, BigDecimal amount, UUID idempotencyKey) {
        Account account = accountRepository
                .findWithLockByIdAndCustomerKeycloakIdAndClosedAtIsNull(id, keycloakId)
                .orElseThrow(() -> new AccountNotFoundException(id));

        Optional<Entry> existingEntry = entryRepository.findByAccountIdAndIdempotencyKey(id, idempotencyKey);
        if (existingEntry.isPresent()) {
            if (!existingEntry.get().matches(Entry.Type.DEPOSIT, amount, null)) {
                throw new IdempotencyKeyAlreadyUsedException();
            }
            return AccountResponse.from(account);
        }

        account.credit(amount);
        entryRepository.save(Entry.deposit(account, amount, idempotencyKey));
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse transfer(UUID id, String keycloakId, String toIban, BigDecimal amount, UUID idempotencyKey) {
        if (!accountRepository.existsByIdAndCustomerKeycloakIdAndClosedAtIsNull(id, keycloakId)) {
            throw new AccountNotFoundException(id);
        }

        UUID toId = accountRepository.findIdByIban(toIban).orElseThrow(() -> new BeneficiaryNotFoundException(toIban));

        if (id.equals(toId)) {
            throw new SameAccountTransferException(id);
        }

        List<Account> accounts = accountRepository.findAllWithLockByIdInOrderById(List.of(id, toId));
        Account fromAccount = accounts.stream()
                .filter(a -> a.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new AccountNotFoundException(id));
        Account toAccount = accounts.stream()
                .filter(a -> a.getId().equals(toId))
                .findFirst()
                .orElseThrow(() -> new BeneficiaryNotFoundException(toIban));

        Optional<Entry> existingEntry = entryRepository.findByAccountIdAndIdempotencyKey(id, idempotencyKey);
        if (existingEntry.isPresent()) {
            if (!existingEntry.get().matches(Entry.Type.TRANSFER, amount.negate(), toAccount.getIban())) {
                throw new IdempotencyKeyAlreadyUsedException();
            }
            return AccountResponse.from(fromAccount);
        }

        // Checked after the replay: a transfer already made stays confirmed once its beneficiary account is closed.
        if (toAccount.isClosed()) {
            throw new BeneficiaryNotFoundException(toIban);
        }

        fromAccount.debit(amount);
        toAccount.credit(amount);

        entryRepository.save(Entry.transferOut(fromAccount, amount, toAccount.getIban(), idempotencyKey));
        entryRepository.save(Entry.transferIn(toAccount, amount, fromAccount.getIban()));

        return AccountResponse.from(fromAccount);
    }
}
