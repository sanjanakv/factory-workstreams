package com.example.crm.dto;

import jakarta.validation.constraints.NotBlank;

/** Body of POST and PUT /api/v1/companies. */
public record CompanyRequest(
        @NotBlank String name,
        String industry,
        String website) {
}
