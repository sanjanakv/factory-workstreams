package com.example.crm.web;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/** Builds the Location header for a resource created by a POST to a collection URL. */
final class Locations {

    private Locations() {
    }

    static URI of(Long id) {
        return ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(id).toUri();
    }
}
