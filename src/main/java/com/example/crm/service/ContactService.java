package com.example.crm.service;

import com.example.crm.dto.ContactRequest;
import com.example.crm.dto.ContactResponse;
import com.example.crm.repository.CompanyRepository;
import com.example.crm.repository.ContactRepository;
import com.example.crm.repository.DealRepository;
import com.example.crm.repository.NoteRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ContactService {

    private final ContactRepository contactRepository;
    private final CompanyRepository companyRepository;
    private final DealRepository dealRepository;
    private final NoteRepository noteRepository;

    public ContactService(ContactRepository contactRepository, CompanyRepository companyRepository,
                          DealRepository dealRepository, NoteRepository noteRepository) {
        this.contactRepository = contactRepository;
        this.companyRepository = companyRepository;
        this.dealRepository = dealRepository;
        this.noteRepository = noteRepository;
    }

    /**
     * Contacts ordered by id. When search is non-blank, keeps contacts whose first name, last name,
     * full name ("First Last") or email contains it, case-insensitively.
     */
    public List<ContactResponse> findAll(String search) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /** @throws com.example.crm.error.NotFoundException if no contact has this id */
    public ContactResponse findById(Long id) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /**
     * Sets createdAt.
     *
     * @throws com.example.crm.error.FieldValidationException ("companyId") if companyId is set but no such company exists
     * @throws com.example.crm.error.ConflictException if another contact has the same email (case-insensitive)
     */
    public ContactResponse create(ContactRequest request) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /**
     * @throws com.example.crm.error.NotFoundException if no contact has this id
     * @throws com.example.crm.error.FieldValidationException ("companyId") if companyId is set but no such company exists
     * @throws com.example.crm.error.ConflictException if another contact has the same email (case-insensitive)
     */
    public ContactResponse update(Long id, ContactRequest request) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /**
     * @throws com.example.crm.error.NotFoundException if no contact has this id
     * @throws com.example.crm.error.ConflictException if any deal or note references the contact
     */
    public void delete(Long id) {
        throw new UnsupportedOperationException("Workstream 1");
    }
}
