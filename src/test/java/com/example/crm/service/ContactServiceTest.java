package com.example.crm.service;

import com.example.crm.dto.CompanyRequest;
import com.example.crm.dto.CompanyResponse;
import com.example.crm.dto.ContactRequest;
import com.example.crm.dto.ContactResponse;
import com.example.crm.dto.DealRequest;
import com.example.crm.dto.NoteRequest;
import com.example.crm.error.ConflictException;
import com.example.crm.error.FieldValidationException;
import com.example.crm.error.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContactServiceTest {

    private final ServiceFixture f = new ServiceFixture();
    private final ContactService service = f.contactService;

    private static ContactRequest contact(String first, String last, String email) {
        return new ContactRequest(first, last, email, null, null);
    }

    @Test
    void createWithCompanyIncludesCompanyName() {
        CompanyResponse acme = f.companyService.create(new CompanyRequest("Acme", null, null));

        ContactResponse created = service.create(
                new ContactRequest("Ada", "Lovelace", "ada@example.com", "+44 1234", acme.id()));

        assertThat(created.id()).isNotNull();
        assertThat(created.firstName()).isEqualTo("Ada");
        assertThat(created.lastName()).isEqualTo("Lovelace");
        assertThat(created.email()).isEqualTo("ada@example.com");
        assertThat(created.phone()).isEqualTo("+44 1234");
        assertThat(created.companyId()).isEqualTo(acme.id());
        assertThat(created.companyName()).isEqualTo("Acme");
        assertThat(created.createdAt()).isNotNull();
        assertThat(service.findById(created.id())).isEqualTo(created);
    }

    @Test
    void createWithoutCompanyHasNoCompanyName() {
        ContactResponse created = service.create(contact("Ada", "Lovelace", "ada@example.com"));

        assertThat(created.companyId()).isNull();
        assertThat(created.companyName()).isNull();
    }

    @Test
    void createWithUnknownCompanyIsAFieldErrorOnCompanyId() {
        assertThatThrownBy(() -> service.create(new ContactRequest("Ada", "Lovelace", "ada@example.com", null, 99L)))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        e -> assertThat(e.getErrors()).containsOnlyKeys("companyId"));
        assertThat(service.findAll(null)).isEmpty();
    }

    @Test
    void duplicateEmailIsAConflict() {
        service.create(contact("Ada", "Lovelace", "ada@example.com"));

        assertThatThrownBy(() -> service.create(contact("Other", "Person", "ada@example.com")))
                .isInstanceOf(ConflictException.class);
        assertThat(service.findAll(null)).hasSize(1);
    }

    @Test
    void duplicateEmailIgnoresCase() {
        service.create(contact("Ada", "Lovelace", "ada@example.com"));

        assertThatThrownBy(() -> service.create(contact("Other", "Person", "ADA@Example.COM")))
                .isInstanceOf(ConflictException.class);
        assertThat(service.findAll(null)).hasSize(1);
    }

    @Test
    void updateMayKeepOrRecaseItsOwnEmail() {
        ContactResponse ada = service.create(contact("Ada", "Lovelace", "ada@example.com"));

        ContactResponse renamed = service.update(ada.id(), contact("Augusta", "Lovelace", "ada@example.com"));
        ContactResponse recased = service.update(ada.id(), contact("Augusta", "Lovelace", "Ada@Example.com"));

        assertThat(renamed.firstName()).isEqualTo("Augusta");
        assertThat(recased.email()).isEqualTo("Ada@Example.com");
        assertThat(recased.id()).isEqualTo(ada.id());
        assertThat(recased.createdAt()).isEqualTo(ada.createdAt());
    }

    @Test
    void updateToAnotherContactsEmailIsAConflict() {
        service.create(contact("Ada", "Lovelace", "ada@example.com"));
        ContactResponse grace = service.create(contact("Grace", "Hopper", "grace@example.com"));

        assertThatThrownBy(() -> service.update(grace.id(), contact("Grace", "Hopper", "ADA@example.com")))
                .isInstanceOf(ConflictException.class);
        assertThat(service.findById(grace.id()).email()).isEqualTo("grace@example.com");
    }

    @Test
    void updateWithUnknownCompanyIsAFieldErrorOnCompanyId() {
        ContactResponse ada = service.create(contact("Ada", "Lovelace", "ada@example.com"));

        assertThatThrownBy(() -> service.update(ada.id(),
                new ContactRequest("Ada", "Lovelace", "ada@example.com", null, 99L)))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        e -> assertThat(e.getErrors()).containsOnlyKeys("companyId"));
        assertThat(service.findById(ada.id()).companyId()).isNull();
    }

    @Test
    void updateOfUnknownContactThrowsNotFound() {
        assertThatThrownBy(() -> service.update(99L, contact("Ada", "Lovelace", "ada@example.com")))
                .isInstanceOf(NotFoundException.class);
        assertThat(service.findAll(null)).isEmpty();
    }

    @Test
    void findByIdOfUnknownContactThrowsNotFound() {
        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void companyNameFollowsCompanyRename() {
        CompanyResponse acme = f.companyService.create(new CompanyRequest("Acme", null, null));
        ContactResponse ada = service.create(new ContactRequest("Ada", "Lovelace", "ada@example.com", null, acme.id()));

        f.companyService.update(acme.id(), new CompanyRequest("Acme Ltd", null, null));

        assertThat(service.findById(ada.id()).companyName()).isEqualTo("Acme Ltd");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ada", "ADA", "lovelace", "LoveLace", "ada love", "Ada Lovelace", "example.com", "ADA@EXAMPLE"})
    void searchMatchesFirstLastFullNameOrEmailIgnoringCase(String search) {
        ContactResponse ada = service.create(contact("Ada", "Lovelace", "ada@example.com"));
        service.create(contact("Grace", "Hopper", "grace@navy.test"));

        assertThat(service.findAll(search)).containsExactly(ada);
    }

    @Test
    void searchReturnsAllMatchesOrderedById() {
        ContactResponse ada = service.create(contact("Ada", "Lovelace", "ada@example.com"));
        service.create(contact("Grace", "Hopper", "grace@navy.test"));
        ContactResponse alan = service.create(contact("Alan", "Turing", "alan@example.com"));

        assertThat(service.findAll("example")).containsExactly(ada, alan);
        assertThat(service.findAll("nobody")).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void blankSearchReturnsEveryContact(String search) {
        service.create(contact("Ada", "Lovelace", "ada@example.com"));
        service.create(contact("Grace", "Hopper", "grace@navy.test"));

        assertThat(service.findAll(search)).hasSize(2);
    }

    @Test
    void deleteRemovesUnreferencedContact() {
        ContactResponse ada = service.create(contact("Ada", "Lovelace", "ada@example.com"));

        service.delete(ada.id());

        assertThat(service.findAll(null)).isEmpty();
    }

    @Test
    void deleteOfUnknownContactThrowsNotFound() {
        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteOfContactReferencedByDealIsAConflict() {
        ContactResponse ada = service.create(contact("Ada", "Lovelace", "ada@example.com"));
        f.dealService.create(new DealRequest("Engine", new BigDecimal("1000"), null, ada.id()));

        assertThatThrownBy(() -> service.delete(ada.id())).isInstanceOf(ConflictException.class);
        assertThat(service.findById(ada.id())).isEqualTo(ada);
    }

    @Test
    void deleteOfContactReferencedByNoteIsAConflict() {
        ContactResponse ada = service.create(contact("Ada", "Lovelace", "ada@example.com"));
        f.noteService.create(new NoteRequest(ada.id(), "Met at the conference"));

        assertThatThrownBy(() -> service.delete(ada.id())).isInstanceOf(ConflictException.class);
        assertThat(service.findById(ada.id())).isEqualTo(ada);
    }

    @Test
    void emailBecomesAvailableAgainAfterDelete() {
        ContactResponse ada = service.create(contact("Ada", "Lovelace", "ada@example.com"));
        service.delete(ada.id());

        ContactResponse again = service.create(contact("Ada", "Lovelace", "ADA@example.com"));

        assertThat(again.id()).isNotEqualTo(ada.id());
    }
}
