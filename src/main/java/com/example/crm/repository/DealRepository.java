package com.example.crm.repository;

import com.example.crm.model.Deal;
import com.example.crm.model.Stage;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class DealRepository extends InMemoryRepository<Deal> {

    /** Deals ordered by id; a null stage or contactId does not filter. */
    public List<Deal> findByFilters(Stage stage, Long contactId) {
        return findAll(deal -> (stage == null || stage == deal.getStage())
                && (contactId == null || contactId.equals(deal.getContactId())));
    }

    public boolean existsByContactId(Long contactId) {
        return contactId != null && anyMatch(deal -> contactId.equals(deal.getContactId()));
    }
}
