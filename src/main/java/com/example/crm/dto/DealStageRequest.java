package com.example.crm.dto;

import com.example.crm.model.Stage;
import jakarta.validation.constraints.NotNull;

/** Body of PATCH /api/v1/deals/{id}/stage, e.g. {"stage": "WON"}. */
public record DealStageRequest(@NotNull Stage stage) {
}
