package com.example.crm.service;

import com.example.crm.dto.CompanyRequest;
import com.example.crm.dto.CompanyResponse;
import com.example.crm.error.ConflictException;
import com.example.crm.error.NotFoundException;
import com.example.crm.model.Company;
import com.example.crm.repository.CompanyRepository;
import com.example.crm.repository.ContactRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class CompanyService {

    private static final String RESOURCE = "Company";

    private final CompanyRepository companyRepository;
    private final ContactRepository contactRepository;

    public CompanyService(CompanyRepository companyRepository, ContactRepository contactRepository) {
        this.companyRepository = companyRepository;
        this.contactRepository = contactRepository;
    }

    /** All companies ordered by id. */
    public List<CompanyResponse> findAll() {
        return companyRepository.findAll().stream().map(CompanyResponse::from).toList();
    }

    /** @throws com.example.crm.error.NotFoundException if no company has this id */
    public CompanyResponse findById(Long id) {
        return CompanyResponse.from(getCompany(id));
    }

    /** Sets createdAt. */
    public CompanyResponse create(CompanyRequest request) {
        Company company = new Company(null, request.name(), request.industry(), request.website(), Instant.now());
        return CompanyResponse.from(companyRepository.save(company));
    }

    /** @throws com.example.crm.error.NotFoundException if no company has this id */
    public CompanyResponse update(Long id, CompanyRequest request) {
        return companyRepository.callLocked(() -> {
            Company existing = getCompany(id);
            Company updated = new Company(id, request.name(), request.industry(), request.website(),
                    existing.getCreatedAt());
            return CompanyResponse.from(companyRepository.save(updated));
        });
    }

    /**
     * @throws com.example.crm.error.NotFoundException if no company has this id
     * @throws com.example.crm.error.ConflictException if any contact references the company
     */
    public void delete(Long id) {
        // Lock order: contacts, then companies (same as ContactService), so no contact can start
        // referencing this company between the check and the delete.
        contactRepository.runLocked(() -> companyRepository.runLocked(() -> {
            getCompany(id);
            if (contactRepository.existsByCompanyId(id)) {
                throw new ConflictException("Company " + id + " cannot be deleted because contacts reference it");
            }
            companyRepository.deleteById(id);
        }));
    }

    private Company getCompany(Long id) {
        return companyRepository.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, id));
    }
}
