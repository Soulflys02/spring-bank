package io.github.soulflys02.springbank.account;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ProblemDetail;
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
public class AccountController {
    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public List<AccountResponse> getAccounts(@AuthenticationPrincipal Jwt jwt) {
        return accountService.getAccounts(jwt.getSubject());
    }

    @GetMapping("/{id}")
    public AccountResponse getAccount(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return accountService.getAccount(id, jwt.getSubject());
    }

    @PostMapping("/{id}/deposits")
    @ApiResponse(responseCode = "200", description = "The account with its new balance")
    @ApiResponse(
            responseCode = "400",
            description = "Invalid amount",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Account not found",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    public AccountResponse deposit(
            @PathVariable UUID id, @Valid @RequestBody DepositRequest request, @AuthenticationPrincipal Jwt jwt) {
        return accountService.deposit(id, jwt.getSubject(), request.amount());
    }
}
