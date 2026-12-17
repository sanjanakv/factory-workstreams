package com.example.crm.dto;

import com.example.crm.model.Stage;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * Body of POST and PUT /api/v1/deals. stage is optional: on create it defaults to LEAD, on update
 * null keeps the current stage.
 */
public record DealRequest(
        @NotBlank String title,
        @NotNull @PositiveOrZero BigDecimal amount,
        Stage stage,
        @NotNull Long contactId) {
}
