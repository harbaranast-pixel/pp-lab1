package org.example.exception;

public class BusinessRuleViolationException extends IllegalStateException {
    public BusinessRuleViolationException(String message) {
        super(message);
    }
}