package io.github.soulflys02.springbank.account;

import io.github.soulflys02.springbank.account.dto.AccountResponse;
import io.github.soulflys02.springbank.account.dto.DepositRequest;
import io.github.soulflys02.springbank.account.dto.OpenAccountRequest;
import io.github.soulflys02.springbank.account.dto.TransferRequest;
import io.github.soulflys02.springbank.web.ValidationProblemDetail;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

/** OpenAPI documentation of {@link AccountController}, kept out of the controller. */
@Tag(name = "Accounts")
interface AccountControllerDocs {

    @Operation(summary = "List the customer's accounts")
    @ApiResponse(responseCode = "200", description = "The customer's accounts, oldest first")
    List<AccountResponse> getAccounts(Jwt jwt);

    @Operation(summary = "Get one of the customer's accounts")
    @ApiResponse(responseCode = "200", description = "The account")
    @ApiResponse(
            responseCode = "404",
            description = "Account not found",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    AccountResponse getAccount(UUID id, Jwt jwt);

    @Operation(summary = "Deposit money into an account")
    @ApiResponse(responseCode = "200", description = "The account with its new balance")
    @ApiResponse(
            responseCode = "400",
            description = "Invalid amount",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ValidationProblemDetail.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Account not found",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    AccountResponse deposit(UUID id, DepositRequest request, Jwt jwt);

    @Operation(summary = "Transfer money to another account")
    @ApiResponse(responseCode = "200", description = "The account with its new balance")
    @ApiResponse(
            responseCode = "400",
            description = "Invalid amount or IBAN",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ValidationProblemDetail.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Account not found",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Insufficient funds for the transfer",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(
            responseCode = "422",
            description = "Beneficiary account not found or same account",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    AccountResponse transfer(UUID id, TransferRequest request, Jwt jwt);

    @Operation(summary = "Open a new account")
    @ApiResponse(responseCode = "201", description = "The newly created account")
    @ApiResponse(
            responseCode = "400",
            description = "Invalid account name",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ValidationProblemDetail.class)))
    @ApiResponse(
            responseCode = "404",
            description = "The user is not a customer yet",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    ResponseEntity<AccountResponse> openAccount(OpenAccountRequest request, Jwt jwt);
}
