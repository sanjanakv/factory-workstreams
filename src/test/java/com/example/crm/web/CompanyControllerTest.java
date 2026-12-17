package com.example.crm.web;

import com.example.crm.dto.CompanyRequest;
import com.example.crm.dto.CompanyResponse;
import com.example.crm.error.ConflictException;
import com.example.crm.error.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
class CompanyControllerTest extends WebLayerTestSupport {

    private static final CompanyResponse ACME = new CompanyResponse(7L, "Acme", "Software", "https://acme.test", CREATED);

    @Test
    void listReturnsCompanies() throws Exception {
        given(companyService.findAll()).willReturn(List.of(ACME));

        mvc.perform(get("/api/v1/companies"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].name").value("Acme"))
                .andExpect(jsonPath("$[0].industry").value("Software"))
                .andExpect(jsonPath("$[0].website").value("https://acme.test"))
                .andExpect(jsonPath("$[0].createdAt").value("2026-01-02T03:04:05Z"));
    }

    @Test
    void getReturnsCompany() throws Exception {
        given(companyService.findById(7L)).willReturn(ACME);

        mvc.perform(get("/api/v1/companies/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme"));
    }

    @Test
    void getUnknownCompanyIs404Problem() throws Exception {
        given(companyService.findById(99L)).willThrow(new NotFoundException("Company", 99L));

        mvc.perform(get("/api/v1/companies/99"))
                .andExpect(status().isNotFound())
                .andExpect(plainProblem(404, "/api/v1/companies/99", "Company with id 99 not found"));
    }

    @Test
    void nonNumericIdIs400WithErrorForTheParameter() throws Exception {
        mvc.perform(get("/api/v1/companies/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("must be a number"));
        verifyNoInteractions(companyService);
    }

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        CompanyRequest request = new CompanyRequest("Acme", "Software", "https://acme.test");
        given(companyService.create(request)).willReturn(ACME);

        mvc.perform(post("/api/v1/companies").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Acme", "industry": "Software", "website": "https://acme.test"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/companies/7"))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.name").value("Acme"));
        verify(companyService).create(request);
    }

    @Test
    void createWithBlankNameIs400WithFieldError() throws Exception {
        mvc.perform(post("/api/v1/companies").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "  ", "industry": "Software"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(validationProblem("/api/v1/companies"))
                .andExpect(jsonPath("$.errors.name").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(1));
        verifyNoInteractions(companyService);
    }

    @Test
    void malformedJsonIs400WithoutFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/companies").contentType(MediaType.APPLICATION_JSON).content("{\"name\": "))
                .andExpect(status().isBadRequest())
                .andExpect(plainProblem(400, "/api/v1/companies", "Malformed JSON request body"));
        verifyNoInteractions(companyService);
    }

    @Test
    void missingBodyIs400WithoutFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/companies").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(plainProblem(400, "/api/v1/companies", "Required request body is missing"));
        verifyNoInteractions(companyService);
    }

    @Test
    void updateReturnsUpdatedCompany() throws Exception {
        CompanyRequest request = new CompanyRequest("Acme Ltd", null, null);
        given(companyService.update(7L, request))
                .willReturn(new CompanyResponse(7L, "Acme Ltd", null, null, CREATED));

        mvc.perform(put("/api/v1/companies/7").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Acme Ltd"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme Ltd"))
                .andExpect(jsonPath("$.industry").doesNotExist());
        verify(companyService).update(7L, request);
    }

    @Test
    void updateUnknownCompanyIs404() throws Exception {
        given(companyService.update(eq(99L), any())).willThrow(new NotFoundException("Company", 99L));

        mvc.perform(put("/api/v1/companies/99").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "X"}
                        """))
                .andExpect(status().isNotFound())
                .andExpect(plainProblem(404, "/api/v1/companies/99", "Company with id 99 not found"));
    }

    @Test
    void updateWithInvalidBodyIs400AndSkipsService() throws Exception {
        mvc.perform(put("/api/v1/companies/7").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(validationProblem("/api/v1/companies/7"))
                .andExpect(jsonPath("$.errors.name").isNotEmpty());
        verifyNoInteractions(companyService);
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/api/v1/companies/7"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(companyService).delete(7L);
    }

    @Test
    void deleteReferencedCompanyIs409Problem() throws Exception {
        willThrow(new ConflictException("Company 7 is still referenced by 2 contact(s)"))
                .given(companyService).delete(7L);

        mvc.perform(delete("/api/v1/companies/7"))
                .andExpect(status().isConflict())
                .andExpect(plainProblem(409, "/api/v1/companies/7", "Company 7 is still referenced by 2 contact(s)"));
    }

    @Test
    void deleteUnknownCompanyIs404() throws Exception {
        willThrow(new NotFoundException("Company", 99L)).given(companyService).delete(anyLong());

        mvc.perform(delete("/api/v1/companies/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unexpectedErrorIs500ProblemWithoutInternals() throws Exception {
        given(companyService.findAll()).willThrow(new IllegalStateException("secret internals"));

        mvc.perform(get("/api/v1/companies"))
                .andExpect(status().isInternalServerError())
                .andExpect(plainProblem(500, "/api/v1/companies", "An unexpected error occurred"));
    }

    @Test
    void unknownApiPathIs404Problem() throws Exception {
        mvc.perform(get("/api/v1/nothing-here"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }
}
