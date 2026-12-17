package com.example.crm.service;

import com.example.crm.dto.ContactRequest;
import com.example.crm.dto.ContactResponse;
import com.example.crm.dto.DealRequest;
import com.example.crm.dto.DealResponse;
import com.example.crm.error.FieldValidationException;
import com.example.crm.error.NotFoundException;
import com.example.crm.model.Stage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DealServiceTest {

    private final ServiceFixture f = new ServiceFixture();
    private final DealService service = f.dealService;
    private ContactResponse ada;
    private ContactResponse grace;

    @BeforeEach
    void contacts() {
        ada = f.contactService.create(new ContactRequest("Ada", "Lovelace", "ada@example.com", null, null));
        grace = f.contactService.create(new ContactRequest("Grace", "Hopper", "grace@example.com", null, null));
    }

    private DealResponse deal(String title, String amount, Stage stage, Long contactId) {
        return service.create(new DealRequest(title, new BigDecimal(amount), stage, contactId));
    }

    @Test
    void createDefaultsStageToLeadAndFillsDerivedFields() {
        DealResponse created = deal("Engine", "12000", null, ada.id());

        assertThat(created.id()).isNotNull();
        assertThat(created.title()).isEqualTo("Engine");
        assertThat(created.amount()).isEqualByComparingTo("12000");
        assertThat(created.stage()).isEqualTo(Stage.LEAD);
        assertThat(created.contactId()).isEqualTo(ada.id());
        assertThat(created.contactName()).isEqualTo("Ada Lovelace");
        assertThat(created.createdAt()).isNotNull();
        assertThat(created.updatedAt()).isNotNull();
        assertThat(service.findById(created.id())).isEqualTo(created);
    }

    @Test
    void createKeepsAGivenStage() {
        assertThat(deal("Engine", "0", Stage.PROPOSAL, ada.id()).stage()).isEqualTo(Stage.PROPOSAL);
    }

    @Test
    void createWithUnknownContactIsAFieldErrorOnContactId() {
        assertThatThrownBy(() -> deal("Engine", "100", null, 99L))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        e -> assertThat(e.getErrors()).containsOnlyKeys("contactId"));
        assertThat(service.findAll(null, null)).isEmpty();
    }

    @Test
    void findAllFiltersByStageAndContact() {
        DealResponse a1 = deal("A1", "1", Stage.LEAD, ada.id());
        DealResponse a2 = deal("A2", "2", Stage.WON, ada.id());
        DealResponse g1 = deal("G1", "3", Stage.WON, grace.id());
        DealResponse g2 = deal("G2", "4", Stage.LOST, grace.id());

        assertThat(service.findAll(null, null)).containsExactly(a1, a2, g1, g2);
        assertThat(service.findAll(Stage.WON, null)).containsExactly(a2, g1);
        assertThat(service.findAll(null, grace.id())).containsExactly(g1, g2);
        assertThat(service.findAll(Stage.WON, ada.id())).containsExactly(a2);
        assertThat(service.findAll(Stage.QUALIFIED, null)).isEmpty();
        assertThat(service.findAll(null, 99L)).isEmpty();
    }

    @Test
    void findByIdOfUnknownDealThrowsNotFound() {
        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateWithNullStageKeepsStageAndRefreshesUpdatedAt() {
        DealResponse created = deal("Engine", "100", Stage.QUALIFIED, ada.id());

        DealResponse updated = service.update(created.id(),
                new DealRequest("Engine v2", new BigDecimal("250.50"), null, grace.id()));

        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.title()).isEqualTo("Engine v2");
        assertThat(updated.amount()).isEqualByComparingTo("250.50");
        assertThat(updated.stage()).isEqualTo(Stage.QUALIFIED);
        assertThat(updated.contactId()).isEqualTo(grace.id());
        assertThat(updated.contactName()).isEqualTo("Grace Hopper");
        assertThat(updated.createdAt()).isEqualTo(created.createdAt());
        assertThat(updated.updatedAt()).isAfterOrEqualTo(created.updatedAt());
        assertThat(service.findById(created.id())).isEqualTo(updated);
    }

    @Test
    void updateWithStageChangesStage() {
        DealResponse created = deal("Engine", "100", null, ada.id());

        DealResponse updated = service.update(created.id(),
                new DealRequest("Engine", new BigDecimal("100"), Stage.LOST, ada.id()));

        assertThat(updated.stage()).isEqualTo(Stage.LOST);
    }

    @Test
    void updateWithUnknownContactIsAFieldErrorAndChangesNothing() {
        DealResponse created = deal("Engine", "100", null, ada.id());

        assertThatThrownBy(() -> service.update(created.id(),
                new DealRequest("Engine", new BigDecimal("100"), null, 99L)))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        e -> assertThat(e.getErrors()).containsOnlyKeys("contactId"));
        assertThat(service.findById(created.id())).isEqualTo(created);
    }

    @Test
    void updateOfUnknownDealThrowsNotFound() {
        assertThatThrownBy(() -> service.update(99L, new DealRequest("X", BigDecimal.ONE, null, ada.id())))
                .isInstanceOf(NotFoundException.class);
        assertThat(service.findAll(null, null)).isEmpty();
    }

    @Test
    void updateStageChangesOnlyStageAndUpdatedAt() {
        DealResponse created = deal("Engine", "100", null, ada.id());

        DealResponse moved = service.updateStage(created.id(), Stage.WON);

        assertThat(moved.stage()).isEqualTo(Stage.WON);
        assertThat(moved.title()).isEqualTo(created.title());
        assertThat(moved.amount()).isEqualByComparingTo(created.amount());
        assertThat(moved.contactId()).isEqualTo(created.contactId());
        assertThat(moved.createdAt()).isEqualTo(created.createdAt());
        assertThat(moved.updatedAt()).isAfterOrEqualTo(created.updatedAt());
        assertThat(service.findById(created.id()).stage()).isEqualTo(Stage.WON);
        assertThat(service.findAll(Stage.WON, null)).extracting(DealResponse::id).containsExactly(created.id());
        assertThat(service.findAll(Stage.LEAD, null)).isEmpty();
    }

    @Test
    void updateStageOfUnknownDealThrowsNotFound() {
        assertThatThrownBy(() -> service.updateStage(99L, Stage.WON)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void contactNameFollowsContactRename() {
        DealResponse created = deal("Engine", "100", null, ada.id());

        f.contactService.update(ada.id(), new ContactRequest("Augusta", "King", "ada@example.com", null, null));

        assertThat(service.findById(created.id()).contactName()).isEqualTo("Augusta King");
    }

    @Test
    void deleteRemovesDealAndUnblocksContactDelete() {
        DealResponse created = deal("Engine", "100", null, ada.id());

        service.delete(created.id());
        f.contactService.delete(ada.id());

        assertThat(service.findAll(null, null)).isEmpty();
        assertThat(f.contactService.findAll(null)).containsExactly(grace);
    }

    @Test
    void deleteOfUnknownDealThrowsNotFound() {
        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(NotFoundException.class);
    }
}
