package com.example.crm.model;

import java.time.Instant;

public class Contact implements Identifiable {

    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private Long companyId;
    private Instant createdAt;

    public Contact() {
    }

    public Contact(Long id, String firstName, String lastName, String email, String phone, Long companyId,
                   Instant createdAt) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.companyId = companyId;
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

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public void setCompanyId(Long companyId) {
        this.companyId = companyId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /** "First Last", used wherever a contact is shown by name. */
    public String getFullName() {
        return (firstName + " " + lastName).trim();
    }
}
