package io.github.soulflys02.springbank.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record TransferRequest(
        @NotNull @Positive @Digits(integer = 17, fraction = 2) @Schema(multipleOf = 0.01)
        BigDecimal amount,

        @NotBlank String toIban) {}
