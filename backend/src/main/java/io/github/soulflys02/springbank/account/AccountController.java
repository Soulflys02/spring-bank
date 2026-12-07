package io.github.soulflys02.springbank.account;

import io.github.soulflys02.springbank.account.dto.AccountResponse;
import io.github.soulflys02.springbank.account.dto.DepositRequest;
import io.github.soulflys02.springbank.account.dto.OpenAccountRequest;
import io.github.soulflys02.springbank.account.dto.TransferRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
            @PathVariable UUID id, @Valid @RequestBody DepositRequest request, @AuthenticationPrincipal Jwt jwt) {
        return accountService.deposit(id, jwt.getSubject(), request.amount());
    }

    @Override
    @PostMapping("/{id}/transfers")
    public AccountResponse transfer(
            @PathVariable UUID id, @Valid @RequestBody TransferRequest request, @AuthenticationPrincipal Jwt jwt) {
        return accountService.transfer(id, jwt.getSubject(), request.toIban(), request.amount());
    }

    @Override
    @PostMapping
    public ResponseEntity<AccountResponse> openAccount(
            @Valid @RequestBody OpenAccountRequest request, @AuthenticationPrincipal Jwt jwt) {
        AccountResponse accountResponse = accountService.openAccount(jwt.getSubject(), request.name());
        return ResponseEntity.created(URI.create("/api/v1/accounts/" + accountResponse.id()))
                .body(accountResponse);
    }
}
