package com.example.crm.web;

import com.example.crm.dto.PipelineReport;
import com.example.crm.service.PipelineReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports")
public class ReportController {

    private final PipelineReportService pipelineReportService;

    public ReportController(PipelineReportService pipelineReportService) {
        this.pipelineReportService = pipelineReportService;
    }

    @GetMapping("/pipeline")
    public PipelineReport pipeline() {
        return pipelineReportService.getPipelineReport();
    }
}
