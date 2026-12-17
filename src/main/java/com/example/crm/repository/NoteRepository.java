package com.example.crm.repository;

import com.example.crm.model.Note;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Repository
public class NoteRepository extends InMemoryRepository<Note> {

    private static final Comparator<Note> NEWEST_FIRST = Comparator
            .comparing(Note::getCreatedAt, Comparator.nullsLast(Comparator.<Instant>reverseOrder()))
            .thenComparing(Note::getId, Comparator.reverseOrder());

    /** Notes for the contact, newest first (createdAt descending, then id descending). */
    public List<Note> findByContactIdNewestFirst(Long contactId) {
        return findAll(note -> contactId != null && contactId.equals(note.getContactId())).stream()
                .sorted(NEWEST_FIRST)
                .toList();
    }

    public boolean existsByContactId(Long contactId) {
        return contactId != null && anyMatch(note -> contactId.equals(note.getContactId()));
    }
}
