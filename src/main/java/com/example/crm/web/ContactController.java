package com.example.crm.web;

import com.example.crm.dto.ContactRequest;
import com.example.crm.dto.ContactResponse;
import com.example.crm.dto.NoteResponse;
import com.example.crm.service.ContactService;
import com.example.crm.service.NoteService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/contacts")
@Tag(name = "Contacts")
public class ContactController {

    private final ContactService contactService;
    private final NoteService noteService;

    public ContactController(ContactService contactService, NoteService noteService) {
        this.contactService = contactService;
        this.noteService = noteService;
    }

    @GetMapping
    public List<ContactResponse> list(
            @Parameter(description = "Case-insensitive match on first name, last name, full name or email")
            @RequestParam(required = false) String search) {
        return contactService.findAll(search);
    }

    @GetMapping("/{id}")
    public ContactResponse get(@PathVariable Long id) {
        return contactService.findById(id);
    }

    @GetMapping("/{id}/notes")
    public List<NoteResponse> notes(@PathVariable Long id) {
        return noteService.findByContactId(id);
    }

    @PostMapping
    public ResponseEntity<ContactResponse> create(@Valid @RequestBody ContactRequest request) {
        ContactResponse created = contactService.create(request);
        return ResponseEntity.created(Locations.of(created.id())).body(created);
    }

    @PutMapping("/{id}")
    public ContactResponse update(@PathVariable Long id, @Valid @RequestBody ContactRequest request) {
        return contactService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        contactService.delete(id);
    }
}
