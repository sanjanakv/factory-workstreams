package com.example.crm.web;

import com.example.crm.dto.PipelineReport;
import com.example.crm.dto.StageSummary;
import com.example.crm.model.Stage;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
class ReportControllerTest extends WebLayerTestSupport {

    @Test
    void pipelineReportHasTheContractShape() throws Exception {
        given(pipelineReportService.getPipelineReport()).willReturn(new PipelineReport(List.of(
                new StageSummary(Stage.LEAD, 2, new BigDecimal("15000")),
                new StageSummary(Stage.QUALIFIED, 0, BigDecimal.ZERO),
                new StageSummary(Stage.PROPOSAL, 1, new BigDecimal("8000")),
                new StageSummary(Stage.WON, 1, new BigDecimal("12000")),
                new StageSummary(Stage.LOST, 0, BigDecimal.ZERO)), 4, new BigDecimal("35000")));

        mvc.perform(get("/api/v1/reports/pipeline"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stages.length()").value(5))
                .andExpect(jsonPath("$.stages[*].stage").value(
                        org.hamcrest.Matchers.contains("LEAD", "QUALIFIED", "PROPOSAL", "WON", "LOST")))
                .andExpect(jsonPath("$.stages[0].count").value(2))
                .andExpect(jsonPath("$.stages[0].totalAmount").value(15000))
                .andExpect(jsonPath("$.stages[1].count").value(0))
                .andExpect(jsonPath("$.stages[1].totalAmount").value(0))
                .andExpect(jsonPath("$.totalCount").value(4))
                .andExpect(jsonPath("$.totalAmount").value(35000));
    }
}
