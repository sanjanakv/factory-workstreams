package com.example.crm.dto;

import com.example.crm.model.Stage;

import java.math.BigDecimal;

/** Deal count and summed amount for one stage. */
public record StageSummary(
        Stage stage,
        long count,
        BigDecimal totalAmount) {
}
