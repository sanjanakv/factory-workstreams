package com.example.crm.service;

import com.example.crm.dto.ContactRequest;
import com.example.crm.dto.ContactResponse;
import com.example.crm.dto.NoteRequest;
import com.example.crm.dto.NoteResponse;
import com.example.crm.error.FieldValidationException;
import com.example.crm.error.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NoteServiceTest {

    private final ServiceFixture f = new ServiceFixture();
    private final NoteService service = f.noteService;
    private ContactResponse ada;
    private ContactResponse grace;

    @BeforeEach
    void contacts() {
        ada = f.contactService.create(new ContactRequest("Ada", "Lovelace", "ada@example.com", null, null));
        grace = f.contactService.create(new ContactRequest("Grace", "Hopper", "grace@example.com", null, null));
    }

    @Test
    void createSetsIdAndCreatedAt() {
        NoteResponse note = service.create(new NoteRequest(ada.id(), "Called about the engine"));

        assertThat(note.id()).isNotNull();
        assertThat(note.contactId()).isEqualTo(ada.id());
        assertThat(note.body()).isEqualTo("Called about the engine");
        assertThat(note.createdAt()).isNotNull();
        assertThat(service.findById(note.id())).isEqualTo(note);
    }

    @Test
    void createWithUnknownContactIsAFieldErrorOnContactId() {
        assertThatThrownBy(() -> service.create(new NoteRequest(99L, "Hello")))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        e -> assertThat(e.getErrors()).containsOnlyKeys("contactId"));
        assertThat(service.findAll()).isEmpty();
    }

    @Test
    void findAllIsOrderedById() {
        NoteResponse first = service.create(new NoteRequest(ada.id(), "first"));
        NoteResponse second = service.create(new NoteRequest(grace.id(), "second"));

        assertThat(service.findAll()).containsExactly(first, second);
    }

    @Test
    void findByContactIdReturnsOnlyThatContactsNotesNewestFirst() {
        NoteResponse first = service.create(new NoteRequest(ada.id(), "first"));
        service.create(new NoteRequest(grace.id(), "other contact"));
        NoteResponse second = service.create(new NoteRequest(ada.id(), "second"));
        NoteResponse third = service.create(new NoteRequest(ada.id(), "third"));

        assertThat(service.findByContactId(ada.id())).containsExactly(third, second, first);
    }

    @Test
    void findByContactIdOfContactWithoutNotesIsEmpty() {
        assertThat(service.findByContactId(grace.id())).isEmpty();
    }

    @Test
    void findByContactIdOfUnknownContactThrowsNotFound() {
        assertThatThrownBy(() -> service.findByContactId(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void findByIdOfUnknownNoteThrowsNotFound() {
        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateChangesBodyAndContactButKeepsCreatedAt() {
        NoteResponse note = service.create(new NoteRequest(ada.id(), "draft"));

        NoteResponse updated = service.update(note.id(), new NoteRequest(grace.id(), "final"));

        assertThat(updated.id()).isEqualTo(note.id());
        assertThat(updated.body()).isEqualTo("final");
        assertThat(updated.contactId()).isEqualTo(grace.id());
        assertThat(updated.createdAt()).isEqualTo(note.createdAt());
        assertThat(service.findByContactId(ada.id())).isEmpty();
    }

    @Test
    void updateWithUnknownContactIsAFieldError() {
        NoteResponse note = service.create(new NoteRequest(ada.id(), "draft"));

        assertThatThrownBy(() -> service.update(note.id(), new NoteRequest(99L, "final")))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        e -> assertThat(e.getErrors()).containsOnlyKeys("contactId"));
        assertThat(service.findById(note.id())).isEqualTo(note);
    }

    @Test
    void updateOfUnknownNoteThrowsNotFound() {
        assertThatThrownBy(() -> service.update(99L, new NoteRequest(ada.id(), "x")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteRemovesNoteAndUnblocksContactDelete() {
        NoteResponse note = service.create(new NoteRequest(ada.id(), "draft"));

        service.delete(note.id());
        f.contactService.delete(ada.id());

        assertThat(service.findAll()).isEmpty();
    }

    @Test
    void deleteOfUnknownNoteThrowsNotFound() {
        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(NotFoundException.class);
    }
}
