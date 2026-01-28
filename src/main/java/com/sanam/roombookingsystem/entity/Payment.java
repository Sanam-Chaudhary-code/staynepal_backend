package com.sanam.roombookingsystem.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payments",
        indexes = {
                @Index(name = "idx_payment_gateway_tx_id", columnList = "gateway_transaction_id", unique = true),
                @Index(name = "idx_payment_user_status", columnList = "user_id, status"),
                @Index(name = "idx_payment_created", columnList = "created_at"),
                @Index(name = "idx_payment_type_status", columnList = "type, status")
        })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", unique = true, nullable = false)
    @Builder.Default
    private String publicId = UUID.randomUUID().toString();

    // Nullable → because listing fee payments don't have booking
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    // Nullable → booking payment may not be room-based
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_payment_user"))
    private User user;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    @Builder.Default
    private String currency = "NPR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PaymentGateway gateway = PaymentGateway.KHALTI;

    @Column(name = "gateway_transaction_id", length = 100)
    private String gatewayTransactionId; // pidx

    @Column(name = "gateway_payment_url", length = 1000)
    private String gatewayPaymentUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentType type;

    @Column(name = "order_id", length = 100)
    private String orderId;

    @Column(name = "order_name", length = 500)
    private String orderName;

    @Column(name = "return_url", length = 1000)
    private String returnUrl;

    @Column(name = "webhook_url", length = 1000)
    private String webhookUrl;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "refund_reason", length = 500)
    private String refundReason;

    @Column(name = "metadata", columnDefinition = "TEXT")
    private String metadata; // JSON string for additional data

    @Column(name = "payment_date")
    private LocalDateTime paymentDate;

    @Column(name = "refund_date")
    private LocalDateTime refundDate;

    @Column(name = "expiry_date")
    private LocalDateTime expiryDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "retry_count")
    @Builder.Default
    private Integer retryCount = 0;

    @Column(name = "last_retry_at")
    private LocalDateTime lastRetryAt;

    @Version
    private Long version; // Optimistic locking

    public enum PaymentGateway {
        KHALTI,
        ESEWA,
        IMEPAY,
        CASH,
        BANK_TRANSFER
    }

    public enum PaymentStatus {
        PENDING,
        COMPLETED,
        FAILED,
        REFUNDED,
        CANCELLED,
        EXPIRED,
        REFUND_PENDING,
        REFUND_FAILED
    }

    public enum PaymentType {
        BOOKING,
        LISTING_FEE,
        LOCATION_UNLOCK,
        SECURITY_DEPOSIT,
        SUBSCRIPTION,
        OTHER
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;

        // Set default expiry (15 minutes for Khalti payments)
        if (expiryDate == null && gateway == PaymentGateway.KHALTI) {
            expiryDate = now.plusMinutes(15);
        }

        // Ensure public ID is set
        if (publicId == null) {
            publicId = UUID.randomUUID().toString();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();

        // Auto-expire pending payments
        if (status == PaymentStatus.PENDING && expiryDate != null) {
            if (LocalDateTime.now().isAfter(expiryDate)) {
                status = PaymentStatus.EXPIRED;
            }
        }
    }

    // Helper methods
    public boolean isRefundable() {
        return status == PaymentStatus.COMPLETED &&
                type != PaymentType.LISTING_FEE; // Listing fees are non-refundable
    }

    public boolean isExpired() {
        return status == PaymentStatus.PENDING &&
                expiryDate != null &&
                LocalDateTime.now().isAfter(expiryDate);
    }

    public void markAsRetried() {
        this.retryCount = (retryCount == null ? 1 : retryCount + 1);
        this.lastRetryAt = LocalDateTime.now();
    }

    public void addMetadata(String key, String value) {
        if (metadata == null || metadata.trim().isEmpty()) {
            metadata = "{}";
        }

        try {
            // Simple JSON manipulation (in production, use Jackson/Gson)
            if (metadata.equals("{}")) {
                metadata = String.format("{\"%s\":\"%s\"}", key, value);
            } else {
                metadata = metadata.substring(0, metadata.length() - 1) +
                        String.format(",\"%s\":\"%s\"}", key, value);
            }
        } catch (Exception e) {
            // Fallback - append as text
            metadata = String.format("%s | %s=%s", metadata, key, value);
        }
    }

    public String getMetadataValue(String key) {
        if (metadata == null || metadata.trim().isEmpty()) {
            return null;
        }

        try {
            // Simple JSON parsing (in production, use Jackson/Gson)
            String searchPattern = String.format("\"%s\":\"", key);
            int startIndex = metadata.indexOf(searchPattern);
            if (startIndex == -1) {
                return null;
            }

            startIndex += searchPattern.length();
            int endIndex = metadata.indexOf("\"", startIndex);
            if (endIndex == -1) {
                return null;
            }

            return metadata.substring(startIndex, endIndex);
        } catch (Exception e) {
            return null;
        }
    }

    // Static factory methods for common payment types
    public static Payment createBookingPayment(User user, Booking booking, BigDecimal amount) {
        return Payment.builder()
                .user(user)
                .booking(booking)
                .room(booking.getRoomId())
                .amount(amount)
                .type(PaymentType.BOOKING)
                .orderId("BOOKING-" + booking.getId() + "-" + System.currentTimeMillis())
                .orderName("Booking: " + booking.getRoomId().getTitle())
                .status(PaymentStatus.PENDING) // FIX: Added status
                .createdAt(LocalDateTime.now()) // FIX: Added createdAt
                .expiryDate(LocalDateTime.now().plusMinutes(15)) // FIX: Added expiry
                .build();
    }

    public static Payment createListingFeePayment(User owner, Room room, BigDecimal amount, String listingType) {
        return Payment.builder()
                .user(owner)
                .room(room)
                .amount(amount)
                .type(PaymentType.LISTING_FEE)
                .orderId("LISTING-" + room.getId() + "-" + System.currentTimeMillis())
                .orderName(listingType + " Listing Fee: " + room.getTitle())
                .metadata(String.format("{\"listingType\":\"%s\",\"slots\":%d}",
                        listingType, listingType.equals("Premium") ? 5 : 1))
                .status(PaymentStatus.PENDING) // FIX: Added status
                .createdAt(LocalDateTime.now()) // FIX: Added createdAt
                .expiryDate(LocalDateTime.now().plusMinutes(15)) // FIX: Added expiry
                .build();
    }

    public static Payment createLocationUnlockPayment(User user, Room room) {
        return Payment.builder()
                .user(user)
                .room(room)
                .amount(BigDecimal.valueOf(100))
                .type(PaymentType.LOCATION_UNLOCK)
                .orderId("LOCATION-UNLOCK-" + room.getId() + "-" + System.currentTimeMillis())
                .orderName("Location Unlock: " + room.getTitle())
                .expiryDate(LocalDateTime.now().plusMinutes(15)) // FIX: Changed from 7 days to 15 minutes
                .status(PaymentStatus.PENDING) // FIX: Added status
                .createdAt(LocalDateTime.now()) // FIX: Added createdAt
                .build();
    }
}