package com.example.crm.dto;

import com.example.crm.model.Contact;

import java.time.Instant;

/** companyName is derived from companyId (null when the contact has no company). */
public record ContactResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        Long companyId,
        String companyName,
        Instant createdAt) {

    public static ContactResponse from(Contact contact, String companyName) {
        return new ContactResponse(contact.getId(), contact.getFirstName(), contact.getLastName(),
                contact.getEmail(), contact.getPhone(), contact.getCompanyId(), companyName,
                contact.getCreatedAt());
    }
}
