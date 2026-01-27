package com.sanam.roombookingsystem.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.Accessors;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "rooms", indexes = {
        @Index(name = "idx_room_status", columnList = "listingStatus"),
        @Index(name = "idx_room_location", columnList = "province,district,city"),
        @Index(name = "idx_room_price", columnList = "pricePerMonth"),
        @Index(name = "idx_room_owner", columnList = "owner_id"),
        @Index(name = "idx_duplicate_hash", columnList = "duplicateListingHash", unique = true),
        @Index(name = "idx_room_available_dates", columnList = "availableFrom,availableTo,isAvailable"),
        @Index(name = "idx_room_type_price", columnList = "roomType,pricePerMonth"),
        @Index(name = "idx_room_rating", columnList = "roomRating,ownerRating")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ====== 1. OWNER & RELATIONSHIP ======
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    // ====== 2. BASIC INFO ======
    @Column(nullable = false, length = 150)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RoomType roomType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ListingType listingType = ListingType.NORMAL;

    @Column(name = "is_premium", nullable = false)
    private Boolean isPremium = false;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerMonth;

    @Column(precision = 10, scale = 2)
    private BigDecimal pricePerNight;

    @Column(nullable = false)
    private Integer maxGuests = 1;

    @Column(name = "rejection_reason", nullable = true, length = 500)
    private String rejectionReason;

    @Column
    private LocalDate availableFrom;

    @Column
    private int viewCount;

    @Column
    private int inquiryCount;

    @Column
    private LocalDate availableTo;

    @Column(nullable = false)
    private boolean isAvailable = true;

    @Column(name = "is_deleted", nullable = false)
    private Boolean deleted = false;

    @Column
    private LocalDateTime deletedAt;

    // ====== 3. LOCATION (Structured & Searchable) ======
    @Column(nullable = false, length = 50)
    private String province;

    @Column(nullable = false, length = 50)
    private String district;

    @Column(length = 50)
    private String municipality;

    @Column(nullable = false, length = 50)
    private String city;

    @Column(length = 10)
    private String wardNo;

    @Column(nullable = false, length = 100)
    private String tole;

    @Column(length = 200)
    private String exactAddress;

    @Column(precision = 10, scale = 8)
    private BigDecimal latitude;

    @Column(precision = 11, scale = 8)
    private BigDecimal longitude;

    @ElementCollection
    @CollectionTable(name = "room_nearby_places", joinColumns = @JoinColumn(name = "room_id"))
    @Column(name = "place")
    private List<String> nearbyPlaces = new ArrayList<>();

    // ====== 4. AMENITIES (Flexible) ======
    @ElementCollection
    @CollectionTable(name = "room_amenities", joinColumns = @JoinColumn(name = "room_id"))
    @Column(name = "amenity")
    private List<String> amenities = new ArrayList<>();

    // ====== 5. IMAGES ======
    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("imageOrder asc")
    private List<ImageUpload> images = new ArrayList<>();

    // ====== 6. VERIFICATION DOCUMENTS (Cloudinary URLs) ======
    @Column(length = 500)
    private String citizenshipFrontImage;

    @Column(length = 500)
    private String citizenshipBackImage;

    @Column(length = 500)
    private String selfieWithCitizenship;

    @Column(length = 500)
    private String houseRegistrationDocument;

    @Column(length = 500)
    private String recentElectricityBill;

    @Column(nullable = false)
    private Boolean ownerVerified = false;

    @Column(nullable = false)
    private Boolean adminVerified = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ListingStatus listingStatus = ListingStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String verificationNotes;

    @Column
    private LocalDateTime lastVerifiedAt;

    // ====== 7. PRICE & PAYMENT ======
    @Column(precision = 10, scale = 2)
    private BigDecimal depositAmount;

    @Column(nullable = false)
    private boolean utilityIncluded = false;

    @Column
    private Integer minStayMonths;

    @Enumerated(EnumType.STRING)
    private PaymentFrequency paymentFrequency = PaymentFrequency.MONTHLY;

    // ====== 8. RULES ======
    private boolean allowCouples = true;
    private boolean allowPets = false;
    private boolean allowStudents = true;
    private boolean allowSmoking = false;
    private boolean allowDrinking = false;

    @Column
    private LocalTime curfewTime;

    // ====== 9. CONTACT (Verified) ======
    @Column(length = 15)
    private String contactPhone;

    @Column(length = 100)
    private String contactEmail;

    @Column(length = 50)
    private String preferredCallTime; // e.g., "10AM - 6PM"

    // ====== 10. FRAUD & MODERATION ======
    @Column(nullable = false)
    private int flagCount = 0;

    @Column(nullable = false)
    private boolean isReported = false;

    @Column(nullable = false)
    private boolean isLocked = false;

    @Column(columnDefinition = "TEXT")
    private String blockedReason;

    @Column(length = 64, unique = true)
    private String duplicateListingHash; // SHA-256 of (lat + lon + phone + citizenship)

    // ====== 11. RATINGS ======
    @Column(precision = 3, scale = 2)
    private BigDecimal roomRating = BigDecimal.valueOf(0.0);

    @Column(precision = 3, scale = 2)
    private BigDecimal ownerRating = BigDecimal.valueOf(0.0);

    @Column
    private long totalReviews = 0;

    public enum ListingType {
        NORMAL, PREMIUM
    }

    // RoomType.java
    public enum RoomType {
        SINGLE, DOUBLE, TRIPLE, SHARED, STUDIO,
        ONE_BHK, TWO_BHK, THREE_BHK, APARTMENT, HOUSE, PENTHOUSE
    }

    // ListingStatus.java
    public enum ListingStatus {
        PENDING, APPROVED, REJECTED, FLAGGED, HIDDEN, EXPIRED, BLOCKED
    }

    // PaymentFrequency.java
    public enum PaymentFrequency {
        MONTHLY, WEEKLY, YEARLY
    }

    // ====== 12. TIMESTAMPS ======
    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}