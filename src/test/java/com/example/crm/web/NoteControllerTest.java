package com.example.crm.web;

import com.example.crm.dto.NoteRequest;
import com.example.crm.dto.NoteResponse;
import com.example.crm.error.FieldValidationException;
import com.example.crm.error.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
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
class NoteControllerTest extends WebLayerTestSupport {

    private static final NoteResponse NOTE = new NoteResponse(11L, 3L, "Called about the engine", CREATED);

    @Test
    void listAndGetReturnNotes() throws Exception {
        given(noteService.findAll()).willReturn(List.of(NOTE));
        given(noteService.findById(11L)).willReturn(NOTE);

        mvc.perform(get("/api/v1/notes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(11))
                .andExpect(jsonPath("$[0].contactId").value(3))
                .andExpect(jsonPath("$[0].body").value("Called about the engine"))
                .andExpect(jsonPath("$[0].createdAt").value("2026-01-02T03:04:05Z"));
        mvc.perform(get("/api/v1/notes/11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(11));
    }

    @Test
    void getUnknownNoteIs404() throws Exception {
        given(noteService.findById(99L)).willThrow(new NotFoundException("Note", 99L));

        mvc.perform(get("/api/v1/notes/99"))
                .andExpect(status().isNotFound())
                .andExpect(plainProblem(404, "/api/v1/notes/99", "Note with id 99 not found"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        NoteRequest request = new NoteRequest(3L, "Called about the engine");
        given(noteService.create(request)).willReturn(NOTE);

        mvc.perform(post("/api/v1/notes").contentType(MediaType.APPLICATION_JSON).content("""
                        {"contactId": 3, "body": "Called about the engine"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/notes/11"))
                .andExpect(jsonPath("$.id").value(11));
        verify(noteService).create(request);
    }

    @Test
    void createWithMissingFieldsIs400() throws Exception {
        mvc.perform(post("/api/v1/notes").contentType(MediaType.APPLICATION_JSON).content("""
                        {"body": " "}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(validationProblem("/api/v1/notes"))
                .andExpect(jsonPath("$.errors.body").isNotEmpty())
                .andExpect(jsonPath("$.errors.contactId").isNotEmpty());
        verifyNoInteractions(noteService);
    }

    @Test
    void createForUnknownContactIs400WithContactIdError() throws Exception {
        given(noteService.create(any()))
                .willThrow(new FieldValidationException("contactId", "Contact 99 does not exist"));

        mvc.perform(post("/api/v1/notes").contentType(MediaType.APPLICATION_JSON).content("""
                        {"contactId": 99, "body": "Hello"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(validationProblem("/api/v1/notes"))
                .andExpect(jsonPath("$.errors.contactId").value("Contact 99 does not exist"));
    }

    @Test
    void updateReturnsUpdatedNote() throws Exception {
        NoteRequest request = new NoteRequest(3L, "edited");
        given(noteService.update(11L, request)).willReturn(new NoteResponse(11L, 3L, "edited", CREATED));

        mvc.perform(put("/api/v1/notes/11").contentType(MediaType.APPLICATION_JSON).content("""
                        {"contactId": 3, "body": "edited"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body").value("edited"));
        verify(noteService).update(11L, request);
    }

    @Test
    void deleteReturns204AndUnknownIs404() throws Exception {
        willThrow(new NotFoundException("Note", 99L)).given(noteService).delete(99L);

        mvc.perform(delete("/api/v1/notes/11")).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/notes/99")).andExpect(status().isNotFound());
        verify(noteService).delete(11L);
    }
}
