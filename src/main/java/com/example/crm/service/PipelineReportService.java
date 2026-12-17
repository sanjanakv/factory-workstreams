package com.example.crm.service;

import com.example.crm.dto.PipelineReport;
import com.example.crm.dto.StageSummary;
import com.example.crm.model.Deal;
import com.example.crm.model.Stage;
import com.example.crm.repository.DealRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
public class PipelineReportService {

    private final DealRepository dealRepository;

    public PipelineReportService(DealRepository dealRepository) {
        this.dealRepository = dealRepository;
    }

    /** Count and total amount per stage; every Stage appears, in enum order. */
    public PipelineReport getPipelineReport() {
        List<Deal> deals = dealRepository.findAll();
        Stage[] stages = Stage.values();
        long[] counts = new long[stages.length];
        BigDecimal[] totals = new BigDecimal[stages.length];
        Arrays.fill(totals, BigDecimal.ZERO);
        for (Deal deal : deals) {
            int i = deal.getStage().ordinal();
            counts[i]++;
            if (deal.getAmount() != null) {
                totals[i] = totals[i].add(deal.getAmount());
            }
        }
        List<StageSummary> summaries = new ArrayList<>(stages.length);
        long totalCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (Stage stage : stages) {
            int i = stage.ordinal();
            summaries.add(new StageSummary(stage, counts[i], totals[i]));
            totalCount += counts[i];
            totalAmount = totalAmount.add(totals[i]);
        }
        return new PipelineReport(List.copyOf(summaries), totalCount, totalAmount);
    }
}
