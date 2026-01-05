package com.sanam.roombookingsystem.dto.booking;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;

@Data
public class BookingRequest {

    @NotNull(message = "Room ID is required")
    private Long roomId;

    @NotNull(message = "Check-in date is required")
    @FutureOrPresent(message = "Check-in date cannot be in the past")
    private LocalDate checkInDate;

    @NotNull(message = "Check-out date is required")
    @Future(message = "Check-out date must be in the future")
    private LocalDate checkOutDate;

    @Min(value = 1, message = "At least 1 guest required")
    @Max(value = 10, message = "Maximum 10 guests allowed")
    private Integer guestCount = 1;

    private String specialRequests;

    private String couponCode; // Optional discount

    private String paymentMethod; // "khalti", "esewa", "cod", "bank"

    // Validation: Check-out must be after check-in
    @AssertTrue(message = "Check-out date must be after check-in date")
    public boolean isValidDateRange() {
        return checkInDate != null && checkOutDate != null && checkOutDate.isAfter(checkInDate);
    }

    // Optional: Validate guest count ≤ room max
    @AssertTrue(message = "Guest count exceeds room capacity")
    public boolean isValidGuestCount() {
        return guestCount == null || guestCount <= 10; // Will be checked against room later
    }
}