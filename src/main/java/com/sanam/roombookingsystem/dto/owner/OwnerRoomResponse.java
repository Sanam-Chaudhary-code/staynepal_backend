package com.sanam.roombookingsystem.dto.owner;

import com.sanam.roombookingsystem.entity.Room;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OwnerRoomResponse {
    private Long id;
    private String title;
    private String description;
    private Room.RoomType roomType;
    private BigDecimal pricePerMonth;
    private BigDecimal pricePerNight;
    private Integer maxGuests;
    private boolean isAvailable;
    private LocalDate availableFrom;

    // Location
    private String province;
    private String district;
    private String city;
    private String tole;

    // Status information
    private Room.ListingStatus listingStatus;
    private Boolean adminVerified;
    private Boolean ownerVerified;
    private Integer flagCount;
    private Boolean isReported;
    private Boolean isLocked;

    // Performance metrics
    private BigDecimal roomRating;
    private long totalReviews;
    private int viewCount;
    private int inquiryCount;

    // Images
    private List<String> imageUrls;
    private String primaryImageUrl;

    // Timestamps
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime lastVerifiedAt;

    // Quick actions
    private boolean needsAttention;
    private boolean canEdit;
    private boolean canDelete;
}