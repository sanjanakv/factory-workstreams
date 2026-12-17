package com.example.crm.repository;

import com.example.crm.model.Contact;
import org.springframework.stereotype.Repository;

@Repository
public class ContactRepository extends InMemoryRepository<Contact> {
}
