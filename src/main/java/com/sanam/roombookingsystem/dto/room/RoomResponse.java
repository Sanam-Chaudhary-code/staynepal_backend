package com.sanam.roombookingsystem.dto.room;

import lombok.*;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomResponse {

    private Long id;
    private String title;
    private String description;
    private String roomType;
    private String listingType;  // "NORMAL" or "PREMIUM"
    private boolean isPremium;
    private BigDecimal listingFee;
    private BigDecimal pricePerMonth;
    private BigDecimal pricePerNight;
    private int maxGuests;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate availableFrom;

    private boolean isAvailable;

    // Location
    private String province;
    private String district;
    private String municipality;
    private String city;
    private String wardNo;
    private String tole;
    private String exactAddress;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private List<String> nearbyPlaces;

    // Amenities & Rules
    private List<String> amenities;
    private Boolean allowCouples;
    private Boolean allowPets;
    private Boolean allowStudents;
    private Boolean allowSmoking;
    private Boolean allowDrinking;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime curfewTime;

    // Owner Info
    private String ownerName;
    private String ownerPhone;
    private String ownerEmail;

    // Contact Info
    private String contactPhone;
    private String contactEmail;
    private String preferredCallTime;

    // Status & Rating
    private String listingStatus; // PENDING, APPROVED, REJECTED...
    private Boolean ownerVerified;
    private Boolean adminVerified;
    private BigDecimal roomRating;
    private Long totalReviews;

    // Images
    private List<String> imageUrls;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
