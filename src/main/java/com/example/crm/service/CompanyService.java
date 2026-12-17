package com.example.crm.service;

import com.example.crm.dto.CompanyRequest;
import com.example.crm.dto.CompanyResponse;
import com.example.crm.repository.CompanyRepository;
import com.example.crm.repository.ContactRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final ContactRepository contactRepository;

    public CompanyService(CompanyRepository companyRepository, ContactRepository contactRepository) {
        this.companyRepository = companyRepository;
        this.contactRepository = contactRepository;
    }

    /** All companies ordered by id. */
    public List<CompanyResponse> findAll() {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /** @throws com.example.crm.error.NotFoundException if no company has this id */
    public CompanyResponse findById(Long id) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /** Sets createdAt. */
    public CompanyResponse create(CompanyRequest request) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /** @throws com.example.crm.error.NotFoundException if no company has this id */
    public CompanyResponse update(Long id, CompanyRequest request) {
        throw new UnsupportedOperationException("Workstream 1");
    }

    /**
     * @throws com.example.crm.error.NotFoundException if no company has this id
     * @throws com.example.crm.error.ConflictException if any contact references the company
     */
    public void delete(Long id) {
        throw new UnsupportedOperationException("Workstream 1");
    }
}
