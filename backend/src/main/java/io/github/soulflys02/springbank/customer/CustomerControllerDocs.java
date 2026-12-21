package io.github.soulflys02.springbank.customer;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

/** OpenAPI documentation of {@link CustomerController}, kept out of the controller. */
@Tag(name = "Customers")
interface CustomerControllerDocs {

    @Operation(summary = "Get the current customer")
    @ApiResponse(responseCode = "200", description = "The customer, with the profile updated from the token")
    @ApiResponse(
            responseCode = "404",
            description = "The user is not a customer yet",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    CustomerResponse me(Jwt jwt);

    @Operation(summary = "Become a customer and open a first account")
    @ApiResponse(responseCode = "201", description = "The new customer")
    @ApiResponse(
            responseCode = "409",
            description = "The user is already a customer",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    ResponseEntity<CustomerResponse> create(Jwt jwt);

    @Operation(summary = "Close the current customer and all their accounts")
    @ApiResponse(responseCode = "204", description = "The customer is closed and can no longer sign in")
    @ApiResponse(
            responseCode = "404",
            description = "The user is not a customer, or the customer is already closed",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(
            responseCode = "409",
            description = "The balance of an account is not zero",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    void close(Jwt jwt);
}
