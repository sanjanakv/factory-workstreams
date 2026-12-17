package com.example.crm.service;

import com.example.crm.dto.ContactRequest;
import com.example.crm.dto.DealRequest;
import com.example.crm.dto.DealResponse;
import com.example.crm.dto.PipelineReport;
import com.example.crm.dto.StageSummary;
import com.example.crm.model.Stage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PipelineReportServiceTest {

    private final ServiceFixture f = new ServiceFixture();

    @Test
    void emptyPipelineListsEveryStageWithZeros() {
        PipelineReport report = f.pipelineReportService.getPipelineReport();

        assertThat(report.stages()).extracting(StageSummary::stage).containsExactly(Stage.values());
        assertThat(report.stages()).allSatisfy(s -> {
            assertThat(s.count()).isZero();
            assertThat(s.totalAmount()).isEqualByComparingTo("0");
        });
        assertThat(report.totalCount()).isZero();
        assertThat(report.totalAmount()).isEqualByComparingTo("0");
    }

    @Test
    void groupsCountAndAmountByStage() {
        Long contactId = f.contactService.create(
                new ContactRequest("Ada", "Lovelace", "ada@example.com", null, null)).id();
        deal(contactId, "10000.00", Stage.LEAD);
        deal(contactId, "5000", null);
        deal(contactId, "8000", Stage.PROPOSAL);
        DealResponse toWin = deal(contactId, "12000.50", Stage.PROPOSAL);
        f.dealService.updateStage(toWin.id(), Stage.WON);

        PipelineReport report = f.pipelineReportService.getPipelineReport();

        assertThat(report.stages()).extracting(StageSummary::stage).containsExactly(Stage.values());
        assertStage(report, Stage.LEAD, 2, "15000");
        assertStage(report, Stage.QUALIFIED, 0, "0");
        assertStage(report, Stage.PROPOSAL, 1, "8000");
        assertStage(report, Stage.WON, 1, "12000.50");
        assertStage(report, Stage.LOST, 0, "0");
        assertThat(report.totalCount()).isEqualTo(4);
        assertThat(report.totalAmount()).isEqualByComparingTo("35000.50");
    }

    private DealResponse deal(Long contactId, String amount, Stage stage) {
        return f.dealService.create(new DealRequest("Deal " + amount, new BigDecimal(amount), stage, contactId));
    }

    private static void assertStage(PipelineReport report, Stage stage, long count, String total) {
        StageSummary summary = report.stages().get(stage.ordinal());
        assertThat(summary.stage()).isEqualTo(stage);
        assertThat(summary.count()).as("count of %s", stage).isEqualTo(count);
        assertThat(summary.totalAmount()).as("total of %s", stage).isEqualByComparingTo(total);
    }
}
