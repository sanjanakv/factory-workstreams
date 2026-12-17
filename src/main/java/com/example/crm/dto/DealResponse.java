package com.example.crm.dto;

import com.example.crm.model.Deal;
import com.example.crm.model.Stage;

import java.math.BigDecimal;
import java.time.Instant;

/** contactName is derived from contactId ("First Last"). */
public record DealResponse(
        Long id,
        String title,
        BigDecimal amount,
        Stage stage,
        Long contactId,
        String contactName,
        Instant createdAt,
        Instant updatedAt) {

    public static DealResponse from(Deal deal, String contactName) {
        return new DealResponse(deal.getId(), deal.getTitle(), deal.getAmount(), deal.getStage(),
                deal.getContactId(), contactName, deal.getCreatedAt(), deal.getUpdatedAt());
    }
}
