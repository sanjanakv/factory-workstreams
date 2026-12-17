package com.example.crm.model;

import java.math.BigDecimal;
import java.time.Instant;

public class Deal implements Identifiable {

    private Long id;
    private String title;
    private BigDecimal amount;
    private Stage stage;
    private Long contactId;
    private Instant createdAt;
    private Instant updatedAt;

    public Deal() {
    }

    public Deal(Long id, String title, BigDecimal amount, Stage stage, Long contactId, Instant createdAt,
                Instant updatedAt) {
        this.id = id;
        this.title = title;
        this.amount = amount;
        this.stage = stage;
        this.contactId = contactId;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Stage getStage() {
        return stage;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    public Long getContactId() {
        return contactId;
    }

    public void setContactId(Long contactId) {
        this.contactId = contactId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
