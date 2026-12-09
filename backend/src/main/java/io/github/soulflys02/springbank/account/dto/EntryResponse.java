package io.github.soulflys02.springbank.account.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.github.soulflys02.springbank.account.Entry;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record EntryResponse(
        @Schema(requiredMode = RequiredMode.REQUIRED) UUID id,
        @Schema(requiredMode = RequiredMode.REQUIRED) Entry.Type type,
        @Schema(requiredMode = RequiredMode.REQUIRED) BigDecimal amount,
        String counterpartyIban,
        @Schema(requiredMode = RequiredMode.REQUIRED) Instant createdAt) {
    public static EntryResponse from(Entry entry) {
        return new EntryResponse(
                entry.getId(), entry.getType(), entry.getAmount(), entry.getCounterpartyIban(), entry.getCreatedAt());
    }
}
