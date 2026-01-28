package com.sanam.roombookingsystem.dto.room;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.sanam.roombookingsystem.entity.Room;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomRequest {

    // Basic Info
    @NotBlank(message = "Title is required")
    @Size(max = 150, message = "Title cannot exceed 150 characters")
    private String title;

    private String description;

    @NotNull(message = "Listing type is required")
    private Room.ListingType listingType = Room.ListingType.NORMAL;

    @NotNull(message = "Monthly price is required")
    @Positive(message = "Monthly price must be positive")
    private BigDecimal pricePerMonth;

    @Positive(message = "Nightly price must be positive")
    private BigDecimal pricePerNight;

    @NotNull(message = "Max guests is required")
    @Min(value = 1, message = "Max guests must be at least 1")
    private Integer maxGuests;

    @NotNull(message = "Room type is required")
    private Room.RoomType roomType;

    private Boolean isAvailable = true;

    @NotNull(message = "Available from date is required")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate availableFrom;

    // Location
    @NotBlank(message = "Province is required")
    private String province;

    @NotBlank(message = "District is required")
    private String district;

    private String municipality;

    @NotBlank(message = "City is required")
    private String city;

    private String wardNo;

    @NotBlank(message = "Tole is required")
    private String tole;

    private String exactAddress;

    private BigDecimal latitude;
    private BigDecimal longitude;

    // Make nearbyPlaces robust – accept string, comma-separated, or list
    private List<String> nearbyPlaces = new ArrayList<>();

    @JsonSetter("nearbyPlaces")
    public void setNearbyPlaces(Object value) {
        if (value == null) {
            this.nearbyPlaces = new ArrayList<>();
        } else if (value instanceof String str) {
            this.nearbyPlaces = Arrays.stream(str.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
        } else if (value instanceof List<?> list) {
            this.nearbyPlaces = list.stream()
                    .map(Object::toString)
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
        } else {
            throw new IllegalArgumentException("nearbyPlaces must be a string or list of strings");
        }
    }

    private List<String> amenities = new ArrayList<>();

    // Price & Rules
    private BigDecimal depositAmount;
    private Boolean utilityIncluded;
    private Integer minStayMonths;

    @Pattern(regexp = "MONTHLY|WEEKLY|YEARLY", message = "Payment frequency must be MONTHLY, WEEKLY, or YEARLY")
    private String paymentFrequency;

    private Boolean allowCouples = true;
    private Boolean allowPets = false;
    private Boolean allowStudents = true;
    private Boolean allowSmoking = false;
    private Boolean allowDrinking = false;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime curfewTime;

    @JsonSetter("curfewTime")
    public void setCurfewTime(String value) {
        if (value == null || value.trim().isEmpty()) {
            this.curfewTime = null;
            return;
        }

        String cleaned = value.trim().toUpperCase().replace(" ", "");

        try {
            this.curfewTime = LocalTime.parse(cleaned, DateTimeFormatter.ofPattern("HH:mm"));
            return;
        } catch (DateTimeParseException ignored) {}

        try {
            this.curfewTime = LocalTime.parse(cleaned, DateTimeFormatter.ofPattern("hh:mma"));
            return;
        } catch (DateTimeParseException ignored) {}

        try {
            if (cleaned.endsWith("AM")) {
                cleaned = cleaned.replace("AM", "");
                this.curfewTime = LocalTime.parse(cleaned + " AM", DateTimeFormatter.ofPattern("hh:mm a"));
            } else if (cleaned.endsWith("PM")) {
                cleaned = cleaned.replace("PM", "");
                this.curfewTime = LocalTime.parse(cleaned + " PM", DateTimeFormatter.ofPattern("hh:mm a"));
            }
            return;
        } catch (DateTimeParseException ignored) {}

        throw new IllegalArgumentException("Invalid curfewTime format: '" + value + "'. Use 'HH:mm' (24h) or 'hh:mm AM/PM'");
    }

    // Contact Info
    @NotBlank(message = "Contact phone is required")
    private String contactPhone;

    @Email(message = "Invalid email format")
    private String contactEmail;

    private String preferredCallTime;
}