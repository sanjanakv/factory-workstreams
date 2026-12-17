package com.example.crm.service;

import com.example.crm.dto.NoteRequest;
import com.example.crm.dto.NoteResponse;
import com.example.crm.error.FieldValidationException;
import com.example.crm.error.NotFoundException;
import com.example.crm.model.Note;
import com.example.crm.repository.ContactRepository;
import com.example.crm.repository.NoteRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Writes run under the note repository lock, which ContactService.delete also holds while checking
 * for referencing notes, so a note cannot be attached to a contact that is being deleted.
 */
@Service
public class NoteService {

    private static final String RESOURCE = "Note";

    private final NoteRepository noteRepository;
    private final ContactRepository contactRepository;

    public NoteService(NoteRepository noteRepository, ContactRepository contactRepository) {
        this.noteRepository = noteRepository;
        this.contactRepository = contactRepository;
    }

    /** All notes ordered by id. */
    public List<NoteResponse> findAll() {
        return noteRepository.findAll().stream().map(NoteResponse::from).toList();
    }

    /**
     * Notes for one contact, newest first (createdAt descending, then id descending).
     *
     * @throws com.example.crm.error.NotFoundException if no contact has this id
     */
    public List<NoteResponse> findByContactId(Long contactId) {
        if (!contactRepository.existsById(contactId)) {
            throw new NotFoundException("Contact", contactId);
        }
        return noteRepository.findByContactIdNewestFirst(contactId).stream().map(NoteResponse::from).toList();
    }

    /** @throws com.example.crm.error.NotFoundException if no note has this id */
    public NoteResponse findById(Long id) {
        return NoteResponse.from(getNote(id));
    }

    /**
     * Sets createdAt.
     *
     * @throws com.example.crm.error.FieldValidationException ("contactId") if no such contact exists
     */
    public NoteResponse create(NoteRequest request) {
        return noteRepository.callLocked(() -> {
            requireContact(request.contactId());
            Note note = new Note(null, request.contactId(), request.body(), Instant.now());
            return NoteResponse.from(noteRepository.save(note));
        });
    }

    /**
     * @throws com.example.crm.error.NotFoundException if no note has this id
     * @throws com.example.crm.error.FieldValidationException ("contactId") if no such contact exists
     */
    public NoteResponse update(Long id, NoteRequest request) {
        return noteRepository.callLocked(() -> {
            Note existing = getNote(id);
            requireContact(request.contactId());
            Note updated = new Note(id, request.contactId(), request.body(), existing.getCreatedAt());
            return NoteResponse.from(noteRepository.save(updated));
        });
    }

    /** @throws com.example.crm.error.NotFoundException if no note has this id */
    public void delete(Long id) {
        noteRepository.runLocked(() -> {
            getNote(id);
            noteRepository.deleteById(id);
        });
    }

    private void requireContact(Long contactId) {
        if (!contactRepository.existsById(contactId)) {
            throw new FieldValidationException("contactId", "Contact " + contactId + " does not exist");
        }
    }

    private Note getNote(Long id) {
        return noteRepository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }
}
