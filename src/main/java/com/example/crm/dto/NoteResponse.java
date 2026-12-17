package com.example.crm.dto;

import com.example.crm.model.Note;

import java.time.Instant;

public record NoteResponse(
        Long id,
        Long contactId,
        String body,
        Instant createdAt) {

    public static NoteResponse from(Note note) {
        return new NoteResponse(note.getId(), note.getContactId(), note.getBody(), note.getCreatedAt());
    }
}
