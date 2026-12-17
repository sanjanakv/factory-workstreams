package com.example.crm.service;

import com.example.crm.dto.DealRequest;
import com.example.crm.dto.DealResponse;
import com.example.crm.error.FieldValidationException;
import com.example.crm.error.NotFoundException;
import com.example.crm.model.Deal;
import com.example.crm.model.Stage;
import com.example.crm.repository.ContactRepository;
import com.example.crm.repository.DealRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Writes run under the deal repository lock, which ContactService.delete also holds while checking
 * for referencing deals, so a deal cannot be attached to a contact that is being deleted.
 */
@Service
public class DealService {

    private static final String RESOURCE = "Deal";

    private final DealRepository dealRepository;
    private final ContactRepository contactRepository;

    public DealService(DealRepository dealRepository, ContactRepository contactRepository) {
        this.dealRepository = dealRepository;
        this.contactRepository = contactRepository;
    }

    /** Deals ordered by id, filtered by stage and/or contactId when those are non-null. */
    public List<DealResponse> findAll(Stage stage, Long contactId) {
        return dealRepository.findByFilters(stage, contactId).stream().map(this::toResponse).toList();
    }

    /** @throws com.example.crm.error.NotFoundException if no deal has this id */
    public DealResponse findById(Long id) {
        return toResponse(getDeal(id));
    }

    /**
     * Sets createdAt and updatedAt; stage defaults to LEAD when null.
     *
     * @throws com.example.crm.error.FieldValidationException ("contactId") if no such contact exists
     */
    public DealResponse create(DealRequest request) {
        return dealRepository.callLocked(() -> {
            requireContact(request.contactId());
            Instant now = Instant.now();
            Stage stage = request.stage() != null ? request.stage() : Stage.LEAD;
            Deal deal = new Deal(null, request.title(), request.amount(), stage, request.contactId(), now, now);
            return toResponse(dealRepository.save(deal));
        });
    }

    /**
     * Sets updatedAt; a null stage keeps the current stage.
     *
     * @throws com.example.crm.error.NotFoundException if no deal has this id
     * @throws com.example.crm.error.FieldValidationException ("contactId") if no such contact exists
     */
    public DealResponse update(Long id, DealRequest request) {
        return dealRepository.callLocked(() -> {
            Deal existing = getDeal(id);
            requireContact(request.contactId());
            Stage stage = request.stage() != null ? request.stage() : existing.getStage();
            Deal updated = new Deal(id, request.title(), request.amount(), stage, request.contactId(),
                    existing.getCreatedAt(), Instant.now());
            return toResponse(dealRepository.save(updated));
        });
    }

    /**
     * Sets the stage and updatedAt.
     *
     * @throws com.example.crm.error.NotFoundException if no deal has this id
     */
    public DealResponse updateStage(Long id, Stage stage) {
        return dealRepository.callLocked(() -> {
            Deal existing = getDeal(id);
            if (stage == null) {
                throw new FieldValidationException("stage", "must not be null");
            }
            Deal updated = new Deal(id, existing.getTitle(), existing.getAmount(), stage,
                    existing.getContactId(), existing.getCreatedAt(), Instant.now());
            return toResponse(dealRepository.save(updated));
        });
    }

    /** @throws com.example.crm.error.NotFoundException if no deal has this id */
    public void delete(Long id) {
        dealRepository.runLocked(() -> {
            getDeal(id);
            dealRepository.deleteById(id);
        });
    }

    private void requireContact(Long contactId) {
        if (!contactRepository.existsById(contactId)) {
            throw new FieldValidationException("contactId", "Contact " + contactId + " does not exist");
        }
    }

    private Deal getDeal(Long id) {
        return dealRepository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }

    private DealResponse toResponse(Deal deal) {
        return DealResponse.from(deal, contactRepository.findFullNameById(deal.getContactId()));
    }
}
