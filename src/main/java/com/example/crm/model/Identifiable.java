package com.example.crm.model;

/**
 * An entity with a Long id assigned by {@link com.example.crm.repository.InMemoryRepository}.
 */
public interface Identifiable {

    Long getId();

    void setId(Long id);
}
