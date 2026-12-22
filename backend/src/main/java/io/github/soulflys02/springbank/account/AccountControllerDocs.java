package io.github.soulflys02.springbank.account;

import io.github.soulflys02.springbank.account.dto.AccountResponse;
import io.github.soulflys02.springbank.account.dto.DepositRequest;
import io.github.soulflys02.springbank.account.dto.EntryResponse;
import io.github.soulflys02.springbank.account.dto.OpenAccountRequest;
import io.github.soulflys02.springbank.account.dto.RenameAccountRequest;
import io.github.soulflys02.springbank.account.dto.TransferRequest;
import io.github.soulflys02.springbank.web.ValidationProblemDetail;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.web.PagedModel;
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

    @Operation(summary = "List the entries of one of the customer's accounts, one page at a time")
    @ApiResponse(responseCode = "200", description = "One page of the account's entries, newest first")
    @ApiResponse(
            responseCode = "400",
            description = "Invalid page or size",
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
    PagedModel<EntryResponse> getEntries(
            UUID id,
            @Parameter(description = "Page to return, starting at 0") @PositiveOrZero int page,
            @Parameter(description = "Number of entries per page") @Min(1) @Max(100) int size,
            Jwt jwt);

    @Operation(
            summary = "Export the entries of one of the customer's accounts as a CSV file",
            description = "Days start and end at midnight in Luxembourg. Values are separated by semicolons.")
    @ApiResponse(
            responseCode = "200",
            description = "The entries of the period, oldest first, with the balance after each one")
    @ApiResponse(
            responseCode = "400",
            description = "Missing or malformed date, or period that ends before it starts",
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
    ResponseEntity<String> exportEntries(
            UUID id,
            @Parameter(description = "First day of the period") LocalDate from,
            @Parameter(description = "Last day of the period, included") LocalDate to,
            Jwt jwt);

    @Operation(
            summary = "Deposit money into an account",
            description = "A request replayed with the same Idempotency-Key is not deposited twice.")
    @ApiResponse(
            responseCode = "200",
            description = "The account with its new balance, or as it is now for a replayed request")
    @ApiResponse(
            responseCode = "400",
            description = "Invalid amount, or missing or invalid Idempotency-Key header",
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
            responseCode = "422",
            description = "Idempotency-Key already used for another request",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    AccountResponse deposit(
            UUID id,
            @Valid DepositRequest request,
            @Parameter(description = "A UUID chosen by the client, the same for every retry of one operation")
                    UUID idempotencyKey,
            Jwt jwt);

    @Operation(
            summary = "Transfer money to another account",
            description = "A request replayed with the same Idempotency-Key is not transferred twice.")
    @ApiResponse(
            responseCode = "200",
            description = "The account with its new balance, or as it is now for a replayed request")
    @ApiResponse(
            responseCode = "400",
            description = "Invalid amount or IBAN, or missing or invalid Idempotency-Key header",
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
            description =
                    "Beneficiary account not found, same account, or Idempotency-Key already used for another request",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    AccountResponse transfer(
            UUID id,
            @Valid TransferRequest request,
            @Parameter(description = "A UUID chosen by the client, the same for every retry of one operation")
                    UUID idempotencyKey,
            Jwt jwt);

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
    ResponseEntity<AccountResponse> openAccount(@Valid OpenAccountRequest request, Jwt jwt);

    @Operation(
            summary = "Rename one of the customer's accounts",
            description = "The name is the only field of an account that can change.")
    @ApiResponse(responseCode = "200", description = "The account with its new name")
    @ApiResponse(
            responseCode = "400",
            description = "Invalid account name",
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
    AccountResponse renameAccount(UUID id, @Valid RenameAccountRequest request, Jwt jwt);

    @Operation(summary = "Close one of the customer's accounts")
    @ApiResponse(responseCode = "204", description = "The account is closed")
    @ApiResponse(
            responseCode = "404",
            description = "Account not found",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(
            responseCode = "409",
            description = "The account balance is not zero, or it is the customer's last open account",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    void closeAccount(UUID id, Jwt jwt);
}
