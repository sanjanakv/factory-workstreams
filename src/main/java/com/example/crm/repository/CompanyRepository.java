package com.example.crm.repository;

import com.example.crm.model.Company;
import org.springframework.stereotype.Repository;

@Repository
public class CompanyRepository extends InMemoryRepository<Company> {

    /** Name of the company with this id, or null when id is null or unknown. */
    public String findNameById(Long id) {
        return findById(id).map(Company::getName).orElse(null);
    }
}
