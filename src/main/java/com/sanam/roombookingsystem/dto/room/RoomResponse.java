package com.sanam.roombookingsystem.dto.room;

import com.sanam.roombookingsystem.entity.ImageUpload;
import com.sanam.roombookingsystem.entity.Room;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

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

    // Images
    private List<String> imageUrls;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    public static RoomResponse from(Room room) {
        if (room == null) return null;

        return RoomResponse.builder()
                .id(room.getId())
                .title(room.getTitle())
                .description(room.getDescription())
                .roomType(room.getRoomType() != null ? room.getRoomType().name() : null)
                .listingType(room.getListingType() != null ? room.getListingType().name() : null)
                .isPremium(room.getIsPremium() != null ? room.getIsPremium() : false)
//                .listingFee(room.getListingFee())  //not required
                .pricePerMonth(room.getPricePerMonth())
                .pricePerNight(room.getPricePerNight())
                .maxGuests(room.getMaxGuests())
                .availableFrom(room.getAvailableFrom())
                .isAvailable(room.isAvailable())
                .province(room.getProvince())
                .district(room.getDistrict())
                .municipality(room.getMunicipality())
                .city(room.getCity())
                .wardNo(room.getWardNo())
                .tole(room.getTole())
                .exactAddress(room.getExactAddress())
                .latitude(room.getLatitude())
                .longitude(room.getLongitude())
                .nearbyPlaces(room.getNearbyPlaces())
                .amenities(room.getAmenities())
                .allowCouples(room.isAllowCouples())
                .allowPets(room.isAllowPets())
                .allowStudents(room.isAllowStudents())
                .allowSmoking(room.isAllowSmoking())
                .allowDrinking(room.isAllowDrinking())
                .curfewTime(room.getCurfewTime())
                .ownerName(room.getOwner() != null ? room.getOwner().getFullName() : null)
                .ownerPhone(room.getOwner() != null ? room.getOwner().getPhone() : null)
                .ownerEmail(room.getOwner() != null ? room.getOwner().getEmail() : null)
                .contactPhone(room.getContactPhone())
                .contactEmail(room.getContactEmail())
                .preferredCallTime(room.getPreferredCallTime())
                .listingStatus(room.getListingStatus() != null ? room.getListingStatus().name() : null)
                .ownerVerified(room.getOwnerVerified())
                .adminVerified(room.getAdminVerified())
                .imageUrls(room.getImages() != null ?
                        room.getImages().stream()
                                .map(ImageUpload::getImageUrl)
                                .collect(Collectors.toList()) :
                        null)
                .createdAt(room.getCreatedAt())
                .build();
    }
}
