package com.example.crm.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Response of GET /api/v1/reports/pipeline. stages has one entry per Stage, in enum order,
 * including stages with no deals (count 0, totalAmount 0).
 */
public record PipelineReport(
        List<StageSummary> stages,
        long totalCount,
        BigDecimal totalAmount) {
}
