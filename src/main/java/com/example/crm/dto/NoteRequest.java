package com.example.crm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Body of POST and PUT /api/v1/notes. */
public record NoteRequest(
        @NotNull Long contactId,
        @NotBlank String body) {
}
