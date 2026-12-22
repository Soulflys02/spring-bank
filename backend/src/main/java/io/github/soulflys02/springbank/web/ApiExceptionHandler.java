package io.github.soulflys02.springbank.web;

import io.github.soulflys02.springbank.account.exception.AccountNotFoundException;
import io.github.soulflys02.springbank.account.exception.BalanceNotEmptyException;
import io.github.soulflys02.springbank.account.exception.BeneficiaryNotFoundException;
import io.github.soulflys02.springbank.account.exception.IdempotencyKeyAlreadyUsedException;
import io.github.soulflys02.springbank.account.exception.InsufficientFundsException;
import io.github.soulflys02.springbank.account.exception.InvalidPeriodException;
import io.github.soulflys02.springbank.account.exception.LastAccountException;
import io.github.soulflys02.springbank.account.exception.SameAccountTransferException;
import io.github.soulflys02.springbank.customer.CustomerAlreadyExistsException;
import io.github.soulflys02.springbank.customer.CustomerNotFoundException;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(CustomerNotFoundException.class)
    ProblemDetail handleCustomerNotFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Customer not found.");
    }

    @ExceptionHandler(CustomerAlreadyExistsException.class)
    ProblemDetail handleCustomerAlreadyExists() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Customer already exists.");
    }

    @ExceptionHandler(AccountNotFoundException.class)
    ProblemDetail handleAccountNotFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Account not found.");
    }

    @ExceptionHandler(BalanceNotEmptyException.class)
    ProblemDetail handleBalanceNotEmpty() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Cannot close an account whose balance is not zero.");
    }

    @ExceptionHandler(LastAccountException.class)
    ProblemDetail handleLastAccount() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Cannot close the last open account.");
    }

    @ExceptionHandler(SameAccountTransferException.class)
    ProblemDetail handleSameAccountTransfer() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_CONTENT, "Cannot transfer to the same account.");
    }

    @ExceptionHandler(BeneficiaryNotFoundException.class)
    ProblemDetail handleBeneficiaryNotFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, "Beneficiary account not found.");
    }

    @ExceptionHandler(InvalidPeriodException.class)
    ProblemDetail handleInvalidPeriod() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Invalid period: 'from' date is after 'to' date.");
    }

    @ExceptionHandler(IdempotencyKeyAlreadyUsedException.class)
    ProblemDetail handleIdempotencyKeyAlreadyUsed() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_CONTENT,
                "Idempotency-Key already used by another request, which may have succeeded: check the account.");
    }

    @ExceptionHandler(InsufficientFundsException.class)
    ProblemDetail handleInsufficientFunds() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Insufficient funds for the transfer.");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpectedException(Exception ex) {
        log.error("Unexpected error occurred", ex);

        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        error -> error.getField(),
                        error -> Objects.requireNonNullElse(error.getDefaultMessage(), "invalid value"),
                        (first, second) -> first));

        ValidationProblemDetail problem = new ValidationProblemDetail(ex.getBody(), errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = ex.getParameterValidationResults().stream()
                .collect(Collectors.toMap(
                        result -> Objects.requireNonNullElse(
                                result.getMethodParameter().getParameterName(), "parameter"),
                        result -> Objects.requireNonNullElse(
                                result.getResolvableErrors().getFirst().getDefaultMessage(), "invalid value"),
                        (first, second) -> first));

        ValidationProblemDetail problem = new ValidationProblemDetail(ex.getBody(), errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }
}
