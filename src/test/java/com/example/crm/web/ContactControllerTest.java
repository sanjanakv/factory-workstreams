package com.example.crm.web;

import com.example.crm.dto.ContactRequest;
import com.example.crm.dto.ContactResponse;
import com.example.crm.dto.NoteResponse;
import com.example.crm.error.ConflictException;
import com.example.crm.error.FieldValidationException;
import com.example.crm.error.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
class ContactControllerTest extends WebLayerTestSupport {

    private static final ContactResponse ADA = new ContactResponse(
            3L, "Ada", "Lovelace", "ada@example.com", "+44 1234", 7L, "Acme", CREATED);

    @Test
    void listWithoutSearchAsksForAllContacts() throws Exception {
        given(contactService.findAll(any())).willReturn(List.of(ADA));

        mvc.perform(get("/api/v1/contacts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].firstName").value("Ada"))
                .andExpect(jsonPath("$[0].lastName").value("Lovelace"))
                .andExpect(jsonPath("$[0].email").value("ada@example.com"))
                .andExpect(jsonPath("$[0].phone").value("+44 1234"))
                .andExpect(jsonPath("$[0].companyId").value(7))
                .andExpect(jsonPath("$[0].companyName").value("Acme"))
                .andExpect(jsonPath("$[0].createdAt").value("2026-01-02T03:04:05Z"));
        verify(contactService).findAll(argThat(s -> s == null || s.isBlank()));
    }

    @Test
    void listPassesSearchTextToService() throws Exception {
        given(contactService.findAll("ada love")).willReturn(List.of(ADA));

        mvc.perform(get("/api/v1/contacts").param("search", "ada love"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        verify(contactService).findAll("ada love");
    }

    @Test
    void getUnknownContactIs404() throws Exception {
        given(contactService.findById(99L)).willThrow(new NotFoundException("Contact", 99L));

        mvc.perform(get("/api/v1/contacts/99"))
                .andExpect(status().isNotFound())
                .andExpect(plainProblem(404, "/api/v1/contacts/99", "Contact with id 99 not found"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        ContactRequest request = new ContactRequest("Ada", "Lovelace", "ada@example.com", "+44 1234", 7L);
        given(contactService.create(request)).willReturn(ADA);

        mvc.perform(post("/api/v1/contacts").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName": "Ada", "lastName": "Lovelace", "email": "ada@example.com",
                         "phone": "+44 1234", "companyId": 7}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/contacts/3"))
                .andExpect(jsonPath("$.companyName").value("Acme"));
        verify(contactService).create(request);
    }

    @Test
    void createWithInvalidFieldsListsEveryBadField() throws Exception {
        mvc.perform(post("/api/v1/contacts").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName": "", "email": "not-an-email"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(validationProblem("/api/v1/contacts"))
                .andExpect(jsonPath("$.errors.firstName").isNotEmpty())
                .andExpect(jsonPath("$.errors.lastName").isNotEmpty())
                .andExpect(jsonPath("$.errors.email").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(3));
        verifyNoInteractions(contactService);
    }

    @Test
    void createWithUnknownCompanyIs400WithCompanyIdError() throws Exception {
        given(contactService.create(any()))
                .willThrow(new FieldValidationException("companyId", "Company 99 does not exist"));

        mvc.perform(post("/api/v1/contacts").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName": "Ada", "lastName": "Lovelace", "email": "ada@example.com", "companyId": 99}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(validationProblem("/api/v1/contacts"))
                .andExpect(jsonPath("$.errors.companyId").value("Company 99 does not exist"));
    }

    @Test
    void createWithNonNumericCompanyIdIs400WithFieldError() throws Exception {
        mvc.perform(post("/api/v1/contacts").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName": "Ada", "lastName": "Lovelace", "email": "ada@example.com", "companyId": "abc"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.companyId").value("must be a number"));
        verifyNoInteractions(contactService);
    }

    @Test
    void createWithDuplicateEmailIs409() throws Exception {
        given(contactService.create(any()))
                .willThrow(new ConflictException("A contact with email ada@example.com already exists"));

        mvc.perform(post("/api/v1/contacts").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName": "Ada", "lastName": "Lovelace", "email": "ada@example.com"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(plainProblem(409, "/api/v1/contacts", "A contact with email ada@example.com already exists"));
    }

    @Test
    void updateReturnsUpdatedContact() throws Exception {
        ContactRequest request = new ContactRequest("Ada", "King", "ada@example.com", null, null);
        given(contactService.update(3L, request)).willReturn(
                new ContactResponse(3L, "Ada", "King", "ada@example.com", null, null, null, CREATED));

        mvc.perform(put("/api/v1/contacts/3").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName": "Ada", "lastName": "King", "email": "ada@example.com"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("King"))
                .andExpect(jsonPath("$.companyName").doesNotExist());
        verify(contactService).update(3L, request);
    }

    @Test
    void updateToDuplicateEmailIs409() throws Exception {
        given(contactService.update(eq(3L), any()))
                .willThrow(new ConflictException("A contact with email grace@example.com already exists"));

        mvc.perform(put("/api/v1/contacts/3").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName": "Ada", "lastName": "King", "email": "grace@example.com"}
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/api/v1/contacts/3")).andExpect(status().isNoContent());
        verify(contactService).delete(3L);
    }

    @Test
    void deleteReferencedContactIs409() throws Exception {
        willThrow(new ConflictException("Contact 3 is still referenced by deals or notes"))
                .given(contactService).delete(3L);

        mvc.perform(delete("/api/v1/contacts/3"))
                .andExpect(status().isConflict())
                .andExpect(plainProblem(409, "/api/v1/contacts/3", "Contact 3 is still referenced by deals or notes"));
    }

    @Test
    void notesForContactAreReturnedInServiceOrder() throws Exception {
        given(noteService.findByContactId(3L)).willReturn(List.of(
                new NoteResponse(12L, 3L, "newer", UPDATED),
                new NoteResponse(11L, 3L, "older", CREATED)));

        mvc.perform(get("/api/v1/contacts/3/notes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(12))
                .andExpect(jsonPath("$[0].body").value("newer"))
                .andExpect(jsonPath("$[0].contactId").value(3))
                .andExpect(jsonPath("$[0].createdAt").value("2026-01-03T04:05:06Z"))
                .andExpect(jsonPath("$[1].id").value(11));
    }

    @Test
    void notesForUnknownContactIs404() throws Exception {
        given(noteService.findByContactId(99L)).willThrow(new NotFoundException("Contact", 99L));

        mvc.perform(get("/api/v1/contacts/99/notes"))
                .andExpect(status().isNotFound())
                .andExpect(plainProblem(404, "/api/v1/contacts/99/notes", "Contact with id 99 not found"));
    }
}
