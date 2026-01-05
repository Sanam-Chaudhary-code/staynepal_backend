package com.sanam.roombookingsystem.dto.room;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomPublicResponse {

    // Always visible (free)
    private Long id;
    private String title;
    private String description;
    private String roomType;
    private String listingType;
    private boolean isPremium;
    private BigDecimal pricePerMonth;
    private BigDecimal pricePerNight;
    private int maxGuests;
    private LocalDate availableFrom;
    private boolean isAvailable;
    private List<String> amenities;
    private List<String> imageUrls;

    // Visible only after payment (location access)
    private boolean locationUnlocked;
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

    // Contact info (also unlocked after payment)
    private String contactPhone;
    private String contactEmail;
    private String preferredCallTime;
}