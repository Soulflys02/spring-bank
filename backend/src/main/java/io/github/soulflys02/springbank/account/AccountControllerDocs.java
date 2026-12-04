package io.github.soulflys02.springbank.account;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ProblemDetail;
import org.springframework.security.oauth2.jwt.Jwt;

/** OpenAPI documentation of {@link AccountController}, kept out of the controller. */
interface AccountControllerDocs {

    @ApiResponse(responseCode = "200", description = "The customer's accounts, oldest first")
    List<AccountResponse> getAccounts(Jwt jwt);

    @ApiResponse(responseCode = "200", description = "The account")
    @ApiResponse(
            responseCode = "404",
            description = "Account not found",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    AccountResponse getAccount(UUID id, Jwt jwt);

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
    AccountResponse deposit(UUID id, DepositRequest request, Jwt jwt);

    @ApiResponse(responseCode = "200", description = "The account with its new balance")
    @ApiResponse(
            responseCode = "400",
            description = "Invalid amount or IBAN",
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
}
