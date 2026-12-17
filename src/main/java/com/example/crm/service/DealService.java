package com.example.crm.service;

import com.example.crm.dto.DealRequest;
import com.example.crm.dto.DealResponse;
import com.example.crm.model.Stage;
import com.example.crm.repository.ContactRepository;
import com.example.crm.repository.DealRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DealService {

    private final DealRepository dealRepository;
    private final ContactRepository contactRepository;

    public DealService(DealRepository dealRepository, ContactRepository contactRepository) {
        this.dealRepository = dealRepository;
        this.contactRepository = contactRepository;
    }

    /** Deals ordered by id, filtered by stage and/or contactId when those are non-null. */
    public List<DealResponse> findAll(Stage stage, Long contactId) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /** @throws com.example.crm.error.NotFoundException if no deal has this id */
    public DealResponse findById(Long id) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /**
     * Sets createdAt and updatedAt; stage defaults to LEAD when null.
     *
     * @throws com.example.crm.error.FieldValidationException ("contactId") if no such contact exists
     */
    public DealResponse create(DealRequest request) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /**
     * Sets updatedAt; a null stage keeps the current stage.
     *
     * @throws com.example.crm.error.NotFoundException if no deal has this id
     * @throws com.example.crm.error.FieldValidationException ("contactId") if no such contact exists
     */
    public DealResponse update(Long id, DealRequest request) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /**
     * Sets the stage and updatedAt.
     *
     * @throws com.example.crm.error.NotFoundException if no deal has this id
     */
    public DealResponse updateStage(Long id, Stage stage) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /** @throws com.example.crm.error.NotFoundException if no deal has this id */
    public void delete(Long id) {
        throw new UnsupportedOperationException("Workstream 1");
    }
}
