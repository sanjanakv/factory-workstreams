package com.example.crm.model;

import java.time.Instant;

public class Note implements Identifiable {

    private Long id;
    private Long contactId;
    private String body;
    private Instant createdAt;

    public Note() {
    }

    public Note(Long id, Long contactId, String body, Instant createdAt) {
        this.id = id;
        this.contactId = contactId;
        this.body = body;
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

    public Long getContactId() {
        return contactId;
    }

    public void setContactId(Long contactId) {
        this.contactId = contactId;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
