package com.example.crm.service;

import com.example.crm.dto.CompanyRequest;
import com.example.crm.dto.CompanyResponse;
import com.example.crm.dto.ContactRequest;
import com.example.crm.dto.ContactResponse;
import com.example.crm.error.ConflictException;
import com.example.crm.error.NotFoundException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CompanyServiceTest {

    private final ServiceFixture f = new ServiceFixture();
    private final CompanyService service = f.companyService;

    @Test
    void createAssignsIdAndCreatedAt() {
        Instant before = Instant.now();

        CompanyResponse created = service.create(new CompanyRequest("Acme", "Software", "https://acme.test"));

        assertThat(created.id()).isNotNull();
        assertThat(created.name()).isEqualTo("Acme");
        assertThat(created.industry()).isEqualTo("Software");
        assertThat(created.website()).isEqualTo("https://acme.test");
        assertThat(created.createdAt()).isNotNull().isAfterOrEqualTo(before.minusSeconds(1));
        assertThat(service.findById(created.id())).isEqualTo(created);
    }

    @Test
    void findAllIsOrderedById() {
        CompanyResponse a = service.create(new CompanyRequest("A", null, null));
        CompanyResponse b = service.create(new CompanyRequest("B", null, null));

        assertThat(service.findAll()).extracting(CompanyResponse::id).containsExactly(a.id(), b.id());
    }

    @Test
    void findByIdOfUnknownCompanyThrowsNotFound() {
        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateReplacesFieldsAndKeepsIdAndCreatedAt() {
        CompanyResponse created = service.create(new CompanyRequest("Acme", "Software", "https://acme.test"));

        CompanyResponse updated = service.update(created.id(), new CompanyRequest("Acme Ltd", "Retail", null));

        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.name()).isEqualTo("Acme Ltd");
        assertThat(updated.industry()).isEqualTo("Retail");
        assertThat(updated.website()).isNull();
        assertThat(updated.createdAt()).isEqualTo(created.createdAt());
        assertThat(service.findById(created.id())).isEqualTo(updated);
    }

    @Test
    void updateOfUnknownCompanyThrowsNotFoundAndCreatesNothing() {
        assertThatThrownBy(() -> service.update(99L, new CompanyRequest("X", null, null)))
                .isInstanceOf(NotFoundException.class);
        assertThat(service.findAll()).isEmpty();
    }

    @Test
    void deleteRemovesCompany() {
        CompanyResponse created = service.create(new CompanyRequest("Acme", null, null));

        service.delete(created.id());

        assertThat(service.findAll()).isEmpty();
        assertThatThrownBy(() -> service.findById(created.id())).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteOfUnknownCompanyThrowsNotFound() {
        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteOfCompanyReferencedByContactThrowsConflictAndKeepsIt() {
        CompanyResponse company = service.create(new CompanyRequest("Acme", null, null));
        f.contactService.create(new ContactRequest("Ada", "Lovelace", "ada@example.com", null, company.id()));

        assertThatThrownBy(() -> service.delete(company.id())).isInstanceOf(ConflictException.class);
        assertThat(service.findById(company.id())).isEqualTo(company);
    }

    @Test
    void deleteSucceedsOnceNoContactReferencesTheCompany() {
        CompanyResponse company = service.create(new CompanyRequest("Acme", null, null));
        ContactResponse contact = f.contactService.create(
                new ContactRequest("Ada", "Lovelace", "ada@example.com", null, company.id()));
        f.contactService.update(contact.id(), new ContactRequest("Ada", "Lovelace", "ada@example.com", null, null));

        service.delete(company.id());

        assertThat(service.findAll()).isEmpty();
    }
}
