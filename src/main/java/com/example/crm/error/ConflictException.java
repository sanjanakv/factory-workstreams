package com.example.crm.error;

/**
 * The request conflicts with current state (duplicate email, or deleting a record that others
 * reference). Maps to 409.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
