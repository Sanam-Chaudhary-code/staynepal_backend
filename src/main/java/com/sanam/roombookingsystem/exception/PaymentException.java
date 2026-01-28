package com.sanam.roombookingsystem.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class PaymentException extends BusinessException {

    public PaymentException(String message) {
        super(message, HttpStatus.INTERNAL_SERVER_ERROR, "PAYMENT_ERROR");
    }

    public PaymentException(String message, HttpStatus status) {
        super(message, status, "PAYMENT_ERROR");
    }

    public PaymentException(String message, HttpStatus status, String details) {
        super(message, status, "PAYMENT_ERROR", details);
    }

    public PaymentException(String message, Throwable cause) {
        super(message, HttpStatus.INTERNAL_SERVER_ERROR, "PAYMENT_ERROR", cause.getMessage());
    }

    public PaymentException(String message, HttpStatus status, Throwable cause) {
        super(message, status, "PAYMENT_ERROR", cause != null ? cause.getMessage() : null);
    }

    // Specific payment-related exceptions
    public static PaymentException gatewayTimeout() {
        return new PaymentException("Payment gateway timeout", HttpStatus.GATEWAY_TIMEOUT);
    }

    public static PaymentException insufficientFunds() {
        return new PaymentException("Insufficient funds", HttpStatus.BAD_REQUEST);
    }

    public static PaymentException invalidPaymentDetails() {
        return new PaymentException("Invalid payment details", HttpStatus.BAD_REQUEST);
    }

    public static PaymentException duplicateTransaction() {
        return new PaymentException("Duplicate transaction detected", HttpStatus.CONFLICT);
    }
}