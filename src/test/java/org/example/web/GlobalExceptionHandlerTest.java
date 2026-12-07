package org.example.web;

import org.junit.jupiter.api.Test;
import org.example.exception.BusinessRuleViolationException;
import org.example.exception.DuplicateResourceException;
import org.example.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleResourceNotFound_mapsToNotFound() {
        ProblemDetail problem = handler.handleNotFound(
                new ResourceNotFoundException("Order is not found:order-1"));

        assertEquals(HttpStatus.NOT_FOUND.value(), problem.getStatus());
        assertEquals("Order is not found:order-1", problem.getDetail());
        assertEquals("Not Found", problem.getTitle());
    }

    @Test
    void handleDuplicate_mapsToConflict() {
        ProblemDetail problem = handler.handleDuplicate(
                new DuplicateResourceException("Client is already registered in the service"));

        assertEquals(HttpStatus.CONFLICT.value(), problem.getStatus());
        assertEquals("Conflict", problem.getTitle());
    }

    @Test
    void handleIllegalArgument_mapsOtherInvalidArgumentsToBadRequest() {
        ProblemDetail problem = handler.handleIllegalArgument(new IllegalArgumentException("Invalid VIN."));

        assertEquals(HttpStatus.BAD_REQUEST.value(), problem.getStatus());
        assertEquals("Invalid VIN.", problem.getDetail());
    }

    @Test
    void handleIllegalArgument_usesFallbackWhenMessageIsNull() {
        ProblemDetail problem = handler.handleIllegalArgument(new IllegalArgumentException());

        assertEquals("Invalid argument.", problem.getDetail());
    }

    @Test
    void handleBusinessRule_mapsConflictToConflict() {
        ProblemDetail problem = handler.handleBusinessRule(
                new BusinessRuleViolationException("Invalid transition."));

        assertEquals(HttpStatus.CONFLICT.value(), problem.getStatus());
        assertEquals("Business Rule Violation", problem.getTitle());
        assertEquals("Invalid transition.", problem.getDetail());
    }

    @Test
    void handleDataIntegrity_mapsConflict() {
        ProblemDetail problem = handler.handleDataIntegrity(new DataIntegrityViolationException("duplicate"));

        assertEquals(HttpStatus.CONFLICT.value(), problem.getStatus());
        assertEquals("Conflict", problem.getTitle());
    }

    @Test
    void handleUnexpected_mapsInternalServerError() {
        ProblemDetail problem = handler.handleUnexpected(new RuntimeException("failure"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), problem.getStatus());
        assertEquals("Unexpected server error.", problem.getDetail());
    }
}
