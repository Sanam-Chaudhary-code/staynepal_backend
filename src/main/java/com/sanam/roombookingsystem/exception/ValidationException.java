package com.sanam.roombookingsystem.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.ArrayList;
import java.util.List;

@Getter
public class ValidationException extends BusinessException {
    private final List<FieldError> fieldErrors;

    public ValidationException(String message) {
        super(message, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        this.fieldErrors = new ArrayList<>();
    }

    public ValidationException(String message, List<FieldError> fieldErrors) {
        super(message, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        this.fieldErrors = fieldErrors != null ? fieldErrors : new ArrayList<>();
    }

    public ValidationException(List<FieldError> fieldErrors) {
        super("Validation failed", HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        this.fieldErrors = fieldErrors != null ? fieldErrors : new ArrayList<>();
    }

    public ValidationException(String field, String message) {
        super("Validation failed for field: " + field, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
        this.fieldErrors = new ArrayList<>();
        this.fieldErrors.add(new FieldError(field, message));
    }

    public ValidationException(String message, Throwable cause) {
        super(message, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", cause.getMessage());
        this.fieldErrors = new ArrayList<>();
    }

    @Getter
    public static class FieldError {
        private final String field;
        private final String message;

        public FieldError(String field, String message) {
            this.field = field;
            this.message = message;
        }
    }

    // Common validation exceptions
    public static ValidationException invalidEmail() {
        return new ValidationException("email", "Invalid email address format");
    }

    public static ValidationException invalidPhone() {
        return new ValidationException("phone", "Invalid phone number format");
    }

    public static ValidationException requiredField(String fieldName) {
        return new ValidationException(fieldName, fieldName + " is required");
    }

    public static ValidationException invalidAmount() {
        return new ValidationException("amount", "Amount must be greater than 0");
    }

    public static ValidationException invalidDateRange() {
        return new ValidationException("dateRange", "End date must be after start date");
    }
}