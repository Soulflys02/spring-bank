package io.github.soulflys02.springbank.account;

import io.github.soulflys02.springbank.account.dto.AccountResponse;
import io.github.soulflys02.springbank.account.dto.DepositRequest;
import io.github.soulflys02.springbank.account.dto.EntryResponse;
import io.github.soulflys02.springbank.account.dto.OpenAccountRequest;
import io.github.soulflys02.springbank.account.dto.RenameAccountRequest;
import io.github.soulflys02.springbank.account.dto.TransferRequest;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController implements AccountControllerDocs {
    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @Override
    @GetMapping
    public List<AccountResponse> getAccounts(@AuthenticationPrincipal Jwt jwt) {
        return accountService.getAccounts(jwt.getSubject());
    }

    @Override
    @GetMapping("/{id}")
    public AccountResponse getAccount(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return accountService.getAccount(id, jwt.getSubject());
    }

    @Override
    @PostMapping("/{id}/deposits")
    public AccountResponse deposit(
            @PathVariable UUID id,
            @RequestBody DepositRequest request,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @AuthenticationPrincipal Jwt jwt) {
        return accountService.deposit(id, jwt.getSubject(), request.amount(), idempotencyKey);
    }

    @Override
    @PostMapping("/{id}/transfers")
    public AccountResponse transfer(
            @PathVariable UUID id,
            @RequestBody TransferRequest request,
            @RequestHeader("Idempotency-Key") UUID idempotencyKey,
            @AuthenticationPrincipal Jwt jwt) {
        return accountService.transfer(id, jwt.getSubject(), request.toIban(), request.amount(), idempotencyKey);
    }

    @Override
    @PostMapping
    public ResponseEntity<AccountResponse> openAccount(
            @RequestBody OpenAccountRequest request, @AuthenticationPrincipal Jwt jwt) {
        AccountResponse accountResponse = accountService.openAccount(jwt.getSubject(), request.name());
        return ResponseEntity.created(URI.create("/api/v1/accounts/" + accountResponse.id()))
                .body(accountResponse);
    }

    @Override
    @GetMapping("/{id}/entries")
    public PagedModel<EntryResponse> getEntries(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal Jwt jwt) {
        return new PagedModel<>(accountService.getEntries(id, jwt.getSubject(), PageRequest.of(page, size)));
    }

    @Override
    @GetMapping(path = "/{id}/entries/export", produces = "text/csv")
    public ResponseEntity<String> exportEntries(
            @PathVariable UUID id,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate to,
            @AuthenticationPrincipal Jwt jwt) {
        String csvContent = accountService.exportEntries(id, jwt.getSubject(), from, to);
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("entries.csv")
                                .build()
                                .toString())
                .body(csvContent);
    }

    @Override
    @PatchMapping("/{id}")
    public AccountResponse renameAccount(
            @PathVariable UUID id, @RequestBody RenameAccountRequest request, @AuthenticationPrincipal Jwt jwt) {
        return accountService.renameAccount(id, jwt.getSubject(), request.name());
    }

    @Override
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void closeAccount(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        accountService.closeAccount(id, jwt.getSubject());
    }
}
