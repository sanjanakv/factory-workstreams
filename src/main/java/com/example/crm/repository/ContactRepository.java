package com.example.crm.repository;

import com.example.crm.model.Contact;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Repository
public class ContactRepository extends InMemoryRepository<Contact> {

    /**
     * True if a contact other than {@code excludeId} has this email, ignoring case. Pass a null
     * excludeId to check all contacts.
     */
    public boolean existsByEmailIgnoreCase(String email, Long excludeId) {
        if (email == null) {
            return false;
        }
        String normalized = normalize(email);
        return anyMatch(contact -> !Objects.equals(contact.getId(), excludeId)
                && contact.getEmail() != null
                && normalize(contact.getEmail()).equals(normalized));
    }

    public boolean existsByCompanyId(Long companyId) {
        return companyId != null && anyMatch(contact -> companyId.equals(contact.getCompanyId()));
    }

    /**
     * Contacts ordered by id whose first name, last name, full name or email contains the text,
     * ignoring case. Null or blank text returns all contacts.
     */
    public List<Contact> search(String text) {
        if (text == null || text.isBlank()) {
            return findAll();
        }
        String needle = normalize(text);
        return findAll(contact -> contains(contact.getFirstName(), needle)
                || contains(contact.getLastName(), needle)
                || contains(contact.getFullName(), needle)
                || contains(contact.getEmail(), needle));
    }

    /** "First Last" of the contact with this id, or null when id is null or unknown. */
    public String findFullNameById(Long id) {
        return findById(id).map(Contact::getFullName).orElse(null);
    }

    private static boolean contains(String value, String needle) {
        return value != null && normalize(value).contains(needle);
    }

    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
