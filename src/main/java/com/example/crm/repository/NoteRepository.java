package com.example.crm.repository;

import com.example.crm.model.Note;
import org.springframework.stereotype.Repository;

@Repository
public class NoteRepository extends InMemoryRepository<Note> {
}
