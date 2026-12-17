package com.example.crm.web;

import com.example.crm.dto.DealRequest;
import com.example.crm.dto.DealResponse;
import com.example.crm.error.FieldValidationException;
import com.example.crm.error.NotFoundException;
import com.example.crm.model.Stage;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
class DealControllerTest extends WebLayerTestSupport {

    private static final DealResponse ENGINE = deal(Stage.LEAD);

    private static DealResponse deal(Stage stage) {
        return new DealResponse(9L, "Engine", new BigDecimal("12000"), stage, 3L, "Ada Lovelace", CREATED, UPDATED);
    }

    @Test
    void listWithoutFiltersPassesNulls() throws Exception {
        given(dealService.findAll(null, null)).willReturn(List.of(ENGINE));

        mvc.perform(get("/api/v1/deals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(9))
                .andExpect(jsonPath("$[0].title").value("Engine"))
                .andExpect(jsonPath("$[0].amount").value(12000))
                .andExpect(jsonPath("$[0].stage").value("LEAD"))
                .andExpect(jsonPath("$[0].contactId").value(3))
                .andExpect(jsonPath("$[0].contactName").value("Ada Lovelace"))
                .andExpect(jsonPath("$[0].createdAt").value("2026-01-02T03:04:05Z"))
                .andExpect(jsonPath("$[0].updatedAt").value("2026-01-03T04:05:06Z"));
        verify(dealService).findAll(null, null);
    }

    @Test
    void listPassesStageAndContactFilters() throws Exception {
        given(dealService.findAll(Stage.WON, 3L)).willReturn(List.of(deal(Stage.WON)));

        mvc.perform(get("/api/v1/deals").param("stage", "WON").param("contactId", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stage").value("WON"));
        verify(dealService).findAll(Stage.WON, 3L);
    }

    @Test
    void listPassesEachFilterAlone() throws Exception {
        mvc.perform(get("/api/v1/deals").param("stage", "PROPOSAL")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/deals").param("contactId", "5")).andExpect(status().isOk());

        verify(dealService).findAll(Stage.PROPOSAL, null);
        verify(dealService).findAll(null, 5L);
    }

    @Test
    void unknownStageFilterIs400WithParameterError() throws Exception {
        mvc.perform(get("/api/v1/deals").param("stage", "DONE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.stage").value("must be one of LEAD, QUALIFIED, PROPOSAL, WON, LOST"));
        verifyNoInteractions(dealService);
    }

    @Test
    void nonNumericContactFilterIs400() throws Exception {
        mvc.perform(get("/api/v1/deals").param("contactId", "ada"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.contactId").value("must be a number"));
        verifyNoInteractions(dealService);
    }

    @Test
    void createWithoutStagePassesNullStageAndReturns201() throws Exception {
        DealRequest request = new DealRequest("Engine", new BigDecimal("12000"), null, 3L);
        given(dealService.create(request)).willReturn(ENGINE);

        mvc.perform(post("/api/v1/deals").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "Engine", "amount": 12000, "contactId": 3}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/deals/9"))
                .andExpect(jsonPath("$.stage").value("LEAD"));
        verify(dealService).create(request);
    }

    @Test
    void createWithStagePassesIt() throws Exception {
        DealRequest request = new DealRequest("Engine", new BigDecimal("0"), Stage.QUALIFIED, 3L);
        given(dealService.create(request)).willReturn(deal(Stage.QUALIFIED));

        mvc.perform(post("/api/v1/deals").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "Engine", "amount": 0, "stage": "QUALIFIED", "contactId": 3}
                        """))
                .andExpect(status().isCreated());
        verify(dealService).create(request);
    }

    @Test
    void createWithInvalidFieldsIs400WithEveryBadField() throws Exception {
        mvc.perform(post("/api/v1/deals").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "", "amount": -1}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(validationProblem("/api/v1/deals"))
                .andExpect(jsonPath("$.errors.title").isNotEmpty())
                .andExpect(jsonPath("$.errors.amount").isNotEmpty())
                .andExpect(jsonPath("$.errors.contactId").isNotEmpty());
        verifyNoInteractions(dealService);
    }

    @Test
    void createWithoutAmountIs400() throws Exception {
        mvc.perform(post("/api/v1/deals").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "Engine", "contactId": 3}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(1));
        verifyNoInteractions(dealService);
    }

    @Test
    void createWithUnknownStageValueIs400WithStageError() throws Exception {
        mvc.perform(post("/api/v1/deals").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "Engine", "amount": 1, "stage": "NOPE", "contactId": 3}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(validationProblem("/api/v1/deals"))
                .andExpect(jsonPath("$.errors.stage").value("must be one of LEAD, QUALIFIED, PROPOSAL, WON, LOST"));
        verifyNoInteractions(dealService);
    }

    @Test
    void createWithNonNumericAmountIs400WithAmountError() throws Exception {
        mvc.perform(post("/api/v1/deals").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "Engine", "amount": "abc", "contactId": 3}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("must be a number"));
        verifyNoInteractions(dealService);
    }

    @Test
    void createWithUnknownContactIs400WithContactIdError() throws Exception {
        given(dealService.create(any()))
                .willThrow(new FieldValidationException("contactId", "Contact 99 does not exist"));

        mvc.perform(post("/api/v1/deals").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "Engine", "amount": 1, "contactId": 99}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(validationProblem("/api/v1/deals"))
                .andExpect(jsonPath("$.errors.contactId").value("Contact 99 does not exist"));
    }

    @Test
    void updatePassesNullStageThrough() throws Exception {
        DealRequest request = new DealRequest("Engine v2", new BigDecimal("15000"), null, 3L);
        given(dealService.update(9L, request)).willReturn(ENGINE);

        mvc.perform(put("/api/v1/deals/9").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "Engine v2", "amount": 15000, "contactId": 3}
                        """))
                .andExpect(status().isOk());
        verify(dealService).update(9L, request);
    }

    @Test
    void updateUnknownDealIs404() throws Exception {
        given(dealService.update(eq(99L), any())).willThrow(new NotFoundException("Deal", 99L));

        mvc.perform(put("/api/v1/deals/99").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "Engine", "amount": 1, "contactId": 3}
                        """))
                .andExpect(status().isNotFound())
                .andExpect(plainProblem(404, "/api/v1/deals/99", "Deal with id 99 not found"));
    }

    @Test
    void patchStageChangesStage() throws Exception {
        given(dealService.updateStage(9L, Stage.WON)).willReturn(deal(Stage.WON));

        mvc.perform(patch("/api/v1/deals/9/stage").contentType(MediaType.APPLICATION_JSON).content("""
                        {"stage": "WON"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(9))
                .andExpect(jsonPath("$.stage").value("WON"));
        verify(dealService).updateStage(9L, Stage.WON);
    }

    @Test
    void patchStageWithoutStageIs400() throws Exception {
        mvc.perform(patch("/api/v1/deals/9/stage").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(validationProblem("/api/v1/deals/9/stage"))
                .andExpect(jsonPath("$.errors.stage").isNotEmpty());
        verifyNoInteractions(dealService);
    }

    @Test
    void patchStageWithUnknownStageIs400() throws Exception {
        mvc.perform(patch("/api/v1/deals/9/stage").contentType(MediaType.APPLICATION_JSON).content("""
                        {"stage": "DONE"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.stage").value("must be one of LEAD, QUALIFIED, PROPOSAL, WON, LOST"));
        verifyNoInteractions(dealService);
    }

    @Test
    void patchStageOfUnknownDealIs404() throws Exception {
        given(dealService.updateStage(99L, Stage.WON)).willThrow(new NotFoundException("Deal", 99L));

        mvc.perform(patch("/api/v1/deals/99/stage").contentType(MediaType.APPLICATION_JSON).content("""
                        {"stage": "WON"}
                        """))
                .andExpect(status().isNotFound())
                .andExpect(plainProblem(404, "/api/v1/deals/99/stage", "Deal with id 99 not found"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete("/api/v1/deals/9")).andExpect(status().isNoContent());
        verify(dealService).delete(9L);
    }
}
