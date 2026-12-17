package com.example.crm.service;

import com.example.crm.dto.PipelineReport;
import com.example.crm.repository.DealRepository;
import org.springframework.stereotype.Service;

@Service
public class PipelineReportService {

    private final DealRepository dealRepository;

    public PipelineReportService(DealRepository dealRepository) {
        this.dealRepository = dealRepository;
    }

    /** Count and total amount per stage; every Stage appears, in enum order. */
    public PipelineReport getPipelineReport() {
        throw new UnsupportedOperationException("Workstream 1");
    }
}
