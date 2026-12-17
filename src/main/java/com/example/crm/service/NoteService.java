package com.example.crm.service;

import com.example.crm.dto.NoteRequest;
import com.example.crm.dto.NoteResponse;
import com.example.crm.repository.ContactRepository;
import com.example.crm.repository.NoteRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NoteService {

    private final NoteRepository noteRepository;
    private final ContactRepository contactRepository;

    public NoteService(NoteRepository noteRepository, ContactRepository contactRepository) {
        this.noteRepository = noteRepository;
        this.contactRepository = contactRepository;
    }

    /** All notes ordered by id. */
    public List<NoteResponse> findAll() {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /**
     * Notes for one contact, newest first (createdAt descending, then id descending).
     *
     * @throws com.example.crm.error.NotFoundException if no contact has this id
     */
    public List<NoteResponse> findByContactId(Long contactId) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /** @throws com.example.crm.error.NotFoundException if no note has this id */
    public NoteResponse findById(Long id) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /**
     * Sets createdAt.
     *
     * @throws com.example.crm.error.FieldValidationException ("contactId") if no such contact exists
     */
    public NoteResponse create(NoteRequest request) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /**
     * @throws com.example.crm.error.NotFoundException if no note has this id
     * @throws com.example.crm.error.FieldValidationException ("contactId") if no such contact exists
     */
    public NoteResponse update(Long id, NoteRequest request) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /** @throws com.example.crm.error.NotFoundException if no note has this id */
    public void delete(Long id) {
        throw new UnsupportedOperationException("Workstream 1");
    }
}
