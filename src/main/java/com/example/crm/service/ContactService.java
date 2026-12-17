package com.example.crm.service;

import com.example.crm.dto.ContactRequest;
import com.example.crm.dto.ContactResponse;
import com.example.crm.error.ConflictException;
import com.example.crm.error.FieldValidationException;
import com.example.crm.error.NotFoundException;
import com.example.crm.model.Contact;
import com.example.crm.repository.CompanyRepository;
import com.example.crm.repository.ContactRepository;
import com.example.crm.repository.DealRepository;
import com.example.crm.repository.NoteRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Writes run under repository locks so that check-then-act sequences (unique email, referential
 * integrity) are atomic. Lock order across services: contacts, then companies; contacts, then
 * deals, then notes.
 */
@Service
public class ContactService {

    private static final String RESOURCE = "Contact";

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
        return contactRepository.search(search).stream().map(this::toResponse).toList();
    }

    /** @throws com.example.crm.error.NotFoundException if no contact has this id */
    public ContactResponse findById(Long id) {
        return toResponse(getContact(id));
    }

    /**
     * Sets createdAt.
     *
     * @throws com.example.crm.error.FieldValidationException ("companyId") if companyId is set but no such company exists
     * @throws com.example.crm.error.ConflictException if another contact has the same email (case-insensitive)
     */
    public ContactResponse create(ContactRequest request) {
        return contactRepository.callLocked(() -> {
            validate(request, null);
            Contact contact = new Contact(null, request.firstName(), request.lastName(), request.email(),
                    request.phone(), request.companyId(), Instant.now());
            return toResponse(contactRepository.save(contact));
        });
    }

    /**
     * @throws com.example.crm.error.NotFoundException if no contact has this id
     * @throws com.example.crm.error.FieldValidationException ("companyId") if companyId is set but no such company exists
     * @throws com.example.crm.error.ConflictException if another contact has the same email (case-insensitive)
     */
    public ContactResponse update(Long id, ContactRequest request) {
        return contactRepository.callLocked(() -> {
            Contact existing = getContact(id);
            validate(request, id);
            Contact updated = new Contact(id, request.firstName(), request.lastName(), request.email(),
                    request.phone(), request.companyId(), existing.getCreatedAt());
            return toResponse(contactRepository.save(updated));
        });
    }

    /**
     * @throws com.example.crm.error.NotFoundException if no contact has this id
     * @throws com.example.crm.error.ConflictException if any deal or note references the contact
     */
    public void delete(Long id) {
        contactRepository.runLocked(() -> dealRepository.runLocked(() -> noteRepository.runLocked(() -> {
            getContact(id);
            boolean hasDeals = dealRepository.existsByContactId(id);
            boolean hasNotes = noteRepository.existsByContactId(id);
            if (hasDeals || hasNotes) {
                String referencedBy = hasDeals && hasNotes ? "deals and notes" : hasDeals ? "deals" : "notes";
                throw new ConflictException("Contact " + id + " cannot be deleted because " + referencedBy
                        + " reference it");
            }
            contactRepository.deleteById(id);
        })));
    }

    private void validate(ContactRequest request, Long selfId) {
        Long companyId = request.companyId();
        if (companyId != null && !companyRepository.existsById(companyId)) {
            throw new FieldValidationException("companyId", "Company " + companyId + " does not exist");
        }
        if (contactRepository.existsByEmailIgnoreCase(request.email(), selfId)) {
            throw new ConflictException("A contact with email " + request.email() + " already exists");
        }
    }

    private Contact getContact(Long id) {
        return contactRepository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }

    private ContactResponse toResponse(Contact contact) {
        return ContactResponse.from(contact, companyRepository.findNameById(contact.getCompanyId()));
    }
}
