package com.example.crm.service;

import com.example.crm.repository.CompanyRepository;
import com.example.crm.repository.ContactRepository;
import com.example.crm.repository.DealRepository;
import com.example.crm.repository.NoteRepository;

/** Real services over fresh in-memory repositories; one instance per test. */
final class ServiceFixture {

    final CompanyRepository companyRepository = new CompanyRepository();
    final ContactRepository contactRepository = new ContactRepository();
    final DealRepository dealRepository = new DealRepository();
    final NoteRepository noteRepository = new NoteRepository();

    final CompanyService companyService = new CompanyService(companyRepository, contactRepository);
    final ContactService contactService =
            new ContactService(contactRepository, companyRepository, dealRepository, noteRepository);
    final DealService dealService = new DealService(dealRepository, contactRepository);
    final NoteService noteService = new NoteService(noteRepository, contactRepository);
    final PipelineReportService pipelineReportService = new PipelineReportService(dealRepository);
}
