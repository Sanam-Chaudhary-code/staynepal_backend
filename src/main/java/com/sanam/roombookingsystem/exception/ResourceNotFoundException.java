package com.sanam.roombookingsystem.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ResourceNotFoundException extends BusinessException {
    private final String resourceName;
    private final String fieldName;
    private final Object fieldValue;

    public ResourceNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND");
        this.resourceName = null;
        this.fieldName = null;
        this.fieldValue = null;
    }

    public ResourceNotFoundException(String resourceName, String fieldName, Object fieldValue) {
        super(String.format("%s not found with %s : '%s'", resourceName, fieldName, fieldValue),
                HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND");
        this.resourceName = resourceName;
        this.fieldName = fieldName;
        this.fieldValue = fieldValue;
    }

    public ResourceNotFoundException(String message, Throwable cause) {
        super(message, HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", cause.getMessage());
        this.resourceName = null;
        this.fieldName = null;
        this.fieldValue = null;
    }

    // Common resource not found exceptions
    public static ResourceNotFoundException userNotFound(Long userId) {
        return new ResourceNotFoundException("User", "id", userId);
    }

    public static ResourceNotFoundException roomNotFound(Long roomId) {
        return new ResourceNotFoundException("Room", "id", roomId);
    }

    public static ResourceNotFoundException bookingNotFound(Long bookingId) {
        return new ResourceNotFoundException("Booking", "id", bookingId);
    }

    public static ResourceNotFoundException paymentNotFound(Long paymentId) {
        return new ResourceNotFoundException("Payment", "id", paymentId);
    }

    public static ResourceNotFoundException paymentNotFound(String pidx) {
        return new ResourceNotFoundException("Payment", "pidx", pidx);
    }
}