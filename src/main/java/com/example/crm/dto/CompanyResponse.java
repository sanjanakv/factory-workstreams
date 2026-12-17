package com.example.crm.dto;

import com.example.crm.model.Company;

import java.time.Instant;

public record CompanyResponse(
        Long id,
        String name,
        String industry,
        String website,
        Instant createdAt) {

    public static CompanyResponse from(Company company) {
        return new CompanyResponse(company.getId(), company.getName(), company.getIndustry(),
                company.getWebsite(), company.getCreatedAt());
    }
}
