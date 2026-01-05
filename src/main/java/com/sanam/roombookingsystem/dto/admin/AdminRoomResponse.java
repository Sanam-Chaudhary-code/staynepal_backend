package com.sanam.roombookingsystem.dto.admin;

import com.sanam.roombookingsystem.entity.ImageUpload;
import com.sanam.roombookingsystem.entity.Room;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Data
@Builder
public class AdminRoomResponse {

    // === IDENTIFICATION ===
    private Long id;

    // === BASIC INFORMATION ===
    private String title;
    private String description;
    private String roomType; // e.g., "Single", "Double", "Apartment"
    private Integer maxGuests;
    private Boolean isAvailable;

    // === PRICING ===
    private BigDecimal pricePerNight;
    private BigDecimal pricePerMonth;

    // === LOCATION ===
    private String province;
    private String district;
    private String city;
    private String tole;

    // === STATUS & VERIFICATION ===
    private String listingStatus;     // e.g., "PENDING", "APPROVED", "REJECTED"
    private Boolean adminVerified;
    private Boolean ownerVerified;
    private Boolean isReported;
    private Integer flagCount;
    private BigDecimal roomRating;
    private Long totalReviews;

    // === OWNER INFORMATION ===
    private String ownerName;
    private String ownerEmail;
    private String ownerPhone;

    // === MEDIA ===
    private List<String> imageUrls;

    // === TIMESTAMPS ===
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Converts a Room entity to AdminRoomResponse DTO with null-safety.
     */
    public static AdminRoomResponse from(Room room) {
        if (room == null) {
            return null;
        }

        return AdminRoomResponse.builder()
                .id(room.getId())
                .title(room.getTitle())
                .description(room.getDescription())
                .roomType(room.getRoomType() != null ? room.getRoomType().name() : null)
                .maxGuests(room.getMaxGuests())
                .isAvailable(room.isAvailable())

                .pricePerNight(room.getPricePerNight())
                .pricePerMonth(room.getPricePerMonth())

                .province(room.getProvince())
                .district(room.getDistrict())
                .city(room.getCity())
                .tole(room.getTole())

                .listingStatus(room.getListingStatus() != null ? room.getListingStatus().name() : null)
                .adminVerified(room.getAdminVerified())
                .ownerVerified(room.getOwnerVerified())
                .isReported(room.isReported())
                .flagCount(room.getFlagCount())
                .roomRating(room.getRoomRating())
                .totalReviews(room.getTotalReviews())

                .ownerName(room.getOwner() != null ? room.getOwner().getFullName() : null)
                .ownerEmail(room.getOwner() != null ? room.getOwner().getEmail() : null)
                .ownerPhone(room.getOwner() != null ? room.getOwner().getPhone() : null)

                .imageUrls(room.getImages() != null ?
                        room.getImages().stream()
                                .filter(img -> !Boolean.TRUE.equals(img.getIsDeleted()))
                                .sorted(Comparator.comparingInt(ImageUpload::getImageOrder))
                                .map(ImageUpload::getImageUrl)
                                .toList()
                        : List.of())

                .createdAt(room.getCreatedAt())
                .updatedAt(room.getUpdatedAt())
                .build();
    }
}