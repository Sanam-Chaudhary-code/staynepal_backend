package com.sanam.roombookingsystem.dto.room;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sanam.roombookingsystem.entity.Room;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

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
    private Room.ListingType listingType = Room.ListingType.NORMAL; // default listing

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

    private List<String> nearbyPlaces;
    private List<String> amenities;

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

    // Contact Info
    @NotBlank(message = "Contact phone is required")
    private String contactPhone;

    @Email(message = "Invalid email format")
    private String contactEmail;

    private String preferredCallTime;
}
