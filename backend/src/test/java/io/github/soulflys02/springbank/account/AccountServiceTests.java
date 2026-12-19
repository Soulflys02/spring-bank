package io.github.soulflys02.springbank.account;

import static io.github.soulflys02.springbank.TestData.ADA_KEYCLOAK_ID;
import static io.github.soulflys02.springbank.TestData.BOB_KEYCLOAK_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import io.github.soulflys02.springbank.TestData;
import io.github.soulflys02.springbank.TestcontainersConfiguration;
import io.github.soulflys02.springbank.account.dto.AccountResponse;
import io.github.soulflys02.springbank.account.exception.BalanceNotEmptyException;
import io.github.soulflys02.springbank.account.exception.InsufficientFundsException;
import io.github.soulflys02.springbank.account.exception.LastAccountException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@Import({TestcontainersConfiguration.class, TestData.class})
class AccountServiceTests {
    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private EntryRepository entryRepository;

    @Autowired
    private TestData testData;

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private AccountResponse adaAccount;

    @BeforeEach
    void setUp() {
        testData.emptyTables();
        adaAccount = testData.openAccountFor(ADA_KEYCLOAK_ID, "Ada", "Lovelace");
    }

    @Test
    void storedBalanceIsTheSumOfTheEntries() {
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.50"), UUID.randomUUID());
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("30.25"), UUID.randomUUID());

        assertThat(storedBalance(adaAccount.id())).isEqualByComparingTo("130.75");
        assertThat(sumOfEntries(adaAccount.id())).isEqualByComparingTo(storedBalance(adaAccount.id()));
    }

    @Test
    void transferKeepsBothBalancesEqualToTheSumOfTheirEntries() {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());

        accountService.transfer(
                adaAccount.id(), ADA_KEYCLOAK_ID, bobAccount.iban(), new BigDecimal("30.25"), UUID.randomUUID());

        assertThat(storedBalance(adaAccount.id())).isEqualByComparingTo("69.75");
        assertThat(sumOfEntries(adaAccount.id())).isEqualByComparingTo(storedBalance(adaAccount.id()));
        assertThat(storedBalance(bobAccount.id())).isEqualByComparingTo("30.25");
        assertThat(sumOfEntries(bobAccount.id())).isEqualByComparingTo(storedBalance(bobAccount.id()));
    }

    @Test
    void refusedTransferCreatesNoEntry() {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());

        assertThatThrownBy(() -> accountService.transfer(
                        adaAccount.id(),
                        ADA_KEYCLOAK_ID,
                        bobAccount.iban(),
                        new BigDecimal("100.01"),
                        UUID.randomUUID()))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(entryRepository.count()).isEqualTo(1);
        assertThat(storedBalance(adaAccount.id())).isEqualByComparingTo("100.00");
        assertThat(storedBalance(bobAccount.id())).isEqualByComparingTo("0");
    }

    @Test
    void concurrentTransfersNeverOverdrawTheAccount() throws InterruptedException {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        Runnable adaSends20ToBob = () -> accountService.transfer(
                adaAccount.id(), ADA_KEYCLOAK_ID, bobAccount.iban(), new BigDecimal("20.00"), UUID.randomUUID());

        List<Throwable> failures = runAtTheSameTime(Collections.nCopies(10, adaSends20ToBob));

        assertThat(failures).hasSize(5).hasOnlyElementsOfType(InsufficientFundsException.class);
        assertThat(storedBalance(adaAccount.id())).isEqualByComparingTo("0");
        assertThat(sumOfEntries(adaAccount.id())).isEqualByComparingTo("0");
        assertThat(storedBalance(bobAccount.id())).isEqualByComparingTo("100");
        assertThat(sumOfEntries(bobAccount.id())).isEqualByComparingTo("100");
    }

    @Test
    void concurrentDepositsAndIncomingTransfersLoseNoCredit() throws InterruptedException {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        Runnable adaSends20ToBob = () -> accountService.transfer(
                adaAccount.id(), ADA_KEYCLOAK_ID, bobAccount.iban(), new BigDecimal("20.00"), UUID.randomUUID());
        Runnable bobDeposits10 = () ->
                accountService.deposit(bobAccount.id(), BOB_KEYCLOAK_ID, new BigDecimal("10.00"), UUID.randomUUID());

        List<Throwable> failures = runAtTheSameTime(List.of(
                adaSends20ToBob, bobDeposits10,
                adaSends20ToBob, bobDeposits10,
                adaSends20ToBob, bobDeposits10,
                adaSends20ToBob, bobDeposits10,
                adaSends20ToBob, bobDeposits10));

        assertThat(failures).isEmpty();
        assertThat(storedBalance(adaAccount.id())).isEqualByComparingTo("0");
        assertThat(sumOfEntries(adaAccount.id())).isEqualByComparingTo("0");
        assertThat(storedBalance(bobAccount.id())).isEqualByComparingTo("150");
        assertThat(sumOfEntries(bobAccount.id())).isEqualByComparingTo("150");
    }

    @Test
    void crossedTransfersDoNotDeadlock() throws InterruptedException {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        accountService.deposit(bobAccount.id(), BOB_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        Runnable adaSends10ToBob = () -> accountService.transfer(
                adaAccount.id(), ADA_KEYCLOAK_ID, bobAccount.iban(), new BigDecimal("10.00"), UUID.randomUUID());
        Runnable bobSends5ToAda = () -> accountService.transfer(
                bobAccount.id(), BOB_KEYCLOAK_ID, adaAccount.iban(), new BigDecimal("5.00"), UUID.randomUUID());

        List<Throwable> failures = runAtTheSameTime(List.of(
                adaSends10ToBob, bobSends5ToAda,
                adaSends10ToBob, bobSends5ToAda,
                adaSends10ToBob, bobSends5ToAda,
                adaSends10ToBob, bobSends5ToAda,
                adaSends10ToBob, bobSends5ToAda));

        assertThat(failures).isEmpty();
        assertThat(storedBalance(adaAccount.id())).isEqualByComparingTo("75");
        assertThat(sumOfEntries(adaAccount.id())).isEqualByComparingTo("75");
        assertThat(storedBalance(bobAccount.id())).isEqualByComparingTo("125");
        assertThat(sumOfEntries(bobAccount.id())).isEqualByComparingTo("125");
    }

    @Test
    void concurrentReplaysOfATransferDebitOnlyOnce() throws InterruptedException {
        AccountResponse bobAccount = testData.openAccountFor(BOB_KEYCLOAK_ID, "Bob", "Smith");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        // One key for every run: the same transfer sent five times, not five transfers.
        UUID idempotencyKey = UUID.randomUUID();
        Runnable adaSends20ToBob = () -> accountService.transfer(
                adaAccount.id(), ADA_KEYCLOAK_ID, bobAccount.iban(), new BigDecimal("20.00"), idempotencyKey);

        List<Throwable> failures = runAtTheSameTime(Collections.nCopies(5, adaSends20ToBob));

        assertThat(failures).isEmpty();
        assertThat(storedBalance(adaAccount.id())).isEqualByComparingTo("80");
        assertThat(sumOfEntries(adaAccount.id())).isEqualByComparingTo("80");
        assertThat(storedBalance(bobAccount.id())).isEqualByComparingTo("20");
        assertThat(sumOfEntries(bobAccount.id())).isEqualByComparingTo("20");
    }

    @Test
    void transferCanBeReplayedAfterTheBeneficiaryAccountIsClosed() {
        AccountResponse savingsAccount = accountService.openAccount(ADA_KEYCLOAK_ID, "Savings account");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        UUID idempotencyKey = UUID.randomUUID();
        accountService.transfer(
                adaAccount.id(), ADA_KEYCLOAK_ID, savingsAccount.iban(), new BigDecimal("20.00"), idempotencyKey);
        accountService.transfer(
                savingsAccount.id(), ADA_KEYCLOAK_ID, adaAccount.iban(), new BigDecimal("20.00"), UUID.randomUUID());
        accountService.closeAccount(savingsAccount.id(), ADA_KEYCLOAK_ID);

        AccountResponse replayed = accountService.transfer(
                adaAccount.id(), ADA_KEYCLOAK_ID, savingsAccount.iban(), new BigDecimal("20.00"), idempotencyKey);

        assertThat(replayed.balance()).isEqualByComparingTo("100");
    }

    @Test
    void concurrentClosuresNeverCloseTheLastAccount() throws InterruptedException {
        AccountResponse savingsAccount = accountService.openAccount(ADA_KEYCLOAK_ID, "Savings account");
        Runnable adaClosesCurrent = () -> accountService.closeAccount(adaAccount.id(), ADA_KEYCLOAK_ID);
        Runnable adaClosesSavings = () -> accountService.closeAccount(savingsAccount.id(), ADA_KEYCLOAK_ID);

        List<Throwable> failures = runAtTheSameTime(List.of(adaClosesCurrent, adaClosesSavings));

        assertThat(failures).hasSize(1).hasOnlyElementsOfType(LastAccountException.class);
        assertThat(accountService.getAccounts(ADA_KEYCLOAK_ID)).hasSize(1);
    }

    @Test
    void renameDoesNotEraseADepositMadeInTheMeantime() {
        TransactionTemplate renaming = new TransactionTemplate(transactionManager);
        TransactionTemplate depositing = new TransactionTemplate(transactionManager);
        depositing.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        // The rename joins this transaction, which stays open until the deposit has committed.
        renaming.executeWithoutResult(renamingStatus -> {
            accountService.renameAccount(adaAccount.id(), ADA_KEYCLOAK_ID, "Holidays");
            depositing.executeWithoutResult(depositingStatus -> accountService.deposit(
                    adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID()));
        });

        assertThat(storedBalance(adaAccount.id())).isEqualByComparingTo("100");
        assertThat(accountService.getAccount(adaAccount.id(), ADA_KEYCLOAK_ID).name())
                .isEqualTo("Holidays");
    }

    @Test
    void closureOfAnAccountCreditedInTheMeantimeIsRefused() {
        AccountResponse savingsAccount = accountService.openAccount(ADA_KEYCLOAK_ID, "Savings account");
        accountService.deposit(adaAccount.id(), ADA_KEYCLOAK_ID, new BigDecimal("100.00"), UUID.randomUUID());
        Runnable adaClosesSavings = () -> accountService.closeAccount(savingsAccount.id(), ADA_KEYCLOAK_ID);
        TransactionTemplate transferring = new TransactionTemplate(transactionManager);

        // The transfer joins this transaction, which stays open until the closure is blocked by its lock.
        CompletableFuture<Void> closure = transferring.execute(transferringStatus -> {
            accountService.transfer(
                    adaAccount.id(),
                    ADA_KEYCLOAK_ID,
                    savingsAccount.iban(),
                    new BigDecimal("100.00"),
                    UUID.randomUUID());
            CompletableFuture<Void> blockedClosure = CompletableFuture.runAsync(adaClosesSavings);
            await().until(() -> jdbcClient
                    .sql("SELECT EXISTS (SELECT 1 FROM pg_locks WHERE NOT granted)")
                    .query(Boolean.class)
                    .single());
            return blockedClosure;
        });

        assertThatThrownBy(closure::join).hasCauseInstanceOf(BalanceNotEmptyException.class);
        assertThat(storedBalance(savingsAccount.id())).isEqualByComparingTo("100");
    }

    /** Starts every task at the same moment, waits for all of them, and returns the exceptions they threw. */
    private List<Throwable> runAtTheSameTime(List<Runnable> tasks) throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        List<Throwable> failures = new CopyOnWriteArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(tasks.size())) {
            for (Runnable task : tasks) {
                executor.submit(() -> {
                    try {
                        start.await();
                        task.run();
                    } catch (Exception e) {
                        failures.add(e);
                    }
                });
            }
            start.countDown();
        } // close() waits for every task to finish
        return failures;
    }

    private BigDecimal storedBalance(UUID accountId) {
        return accountRepository.findById(accountId).orElseThrow().getBalance();
    }

    private BigDecimal sumOfEntries(UUID accountId) {
        return jdbcClient
                .sql("SELECT COALESCE(SUM(amount), 0) FROM entry WHERE account_id = ?")
                .param(accountId)
                .query(BigDecimal.class)
                .single();
    }
}
