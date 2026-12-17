package com.example.crm.model;

import java.time.Instant;

public class Company implements Identifiable {

    private Long id;
    private String name;
    private String industry;
    private String website;
    private Instant createdAt;

    public Company() {
    }

    public Company(Long id, String name, String industry, String website, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.industry = industry;
        this.website = website;
        this.createdAt = createdAt;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIndustry() {
        return industry;
    }

    public void setIndustry(String industry) {
        this.industry = industry;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
