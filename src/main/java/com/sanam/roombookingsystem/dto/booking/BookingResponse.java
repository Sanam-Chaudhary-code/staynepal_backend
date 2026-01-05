package com.sanam.roombookingsystem.dto.booking;

import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.entity.User;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class BookingResponse {

    private Long bookingId;
    private String bookingCode;

    // Room Info
    private Long roomId;
    private String roomTitle;
    private String roomImage;
    private String roomAddress;

    // Owner Info (visible to client only)
    private String ownerName;
    private String ownerPhone;

    // Client Info (visible to owner only — add if needed later)
    // private String clientName;
    // private String clientPhone;

    // Dates & Guests
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private Integer nights;
    private Boolean longTerm;
    private Integer guestCount;

    // Pricing
    private BigDecimal pricePerNight;
    private BigDecimal pricePerMonth;
    private BigDecimal subtotal;
    private BigDecimal platformFee;
    private BigDecimal taxAmount;
    private BigDecimal discount;
    private BigDecimal totalAmount;
    private BigDecimal ownerEarnings;

    // Payment & Status
    private String paymentMethod;
    private String paymentStatus;
    private String transactionId;
    private String status;
    private LocalDateTime cancelledAt;
    private String cancelledBy;  // "CLIENT" or "OWNER"
    private BigDecimal refundAmount;
    private String refundStatus;

    private String specialRequests;
    private LocalDateTime createdAt;

    // Factory method with viewer context
    public static BookingResponse from(Booking booking, Room room, User viewer) {
        String ownerPhone = null;

        // Only show owner phone to the client (tenant)
        if (viewer != null && booking.getClientId().getId().equals(viewer.getId())) {
            ownerPhone = room.getOwner().getPhone();
        }

        // For admin - show everything (optional)
        if (viewer != null && viewer.getRole() == User.Role.ADMIN) {
            ownerPhone = room.getOwner().getPhone();
        }

        return BookingResponse.builder().bookingId(booking.getId()).bookingCode("BKG-" + String.format("%04d", booking.getId())).roomId(room.getId()).roomTitle(room.getTitle()).roomImage(room.getImages().isEmpty() ? null : room.getImages().get(0).getImageUrl()).roomAddress(room.getExactAddress() != null ? room.getExactAddress() : room.getCity()).ownerName(room.getOwner().getFullName()).ownerPhone(ownerPhone)  // ← Hidden from owner
                .checkInDate(booking.getCheckInDate()).checkOutDate(booking.getCheckOutDate()).nights(booking.getNights()).longTerm(booking.getLongTerm()).guestCount(booking.getGuestCount()).pricePerNight(booking.getPricePerNight()).pricePerMonth(booking.getPricePerMonth()).subtotal(booking.getSubtotal()).platformFee(booking.getPlatformFee()).taxAmount(booking.getTaxAmount()).discount(booking.getDiscount()).totalAmount(booking.getTotalAmount()).ownerEarnings(booking.getOwnerEarnings()).paymentMethod(booking.getPaymentMethod()).paymentStatus(booking.getPaymentStatus().name()).transactionId(booking.getTransactionId()).status(booking.getStatus().name()).cancelledAt(booking.getCancelledAt()).cancelledBy(booking.getCancelledBy() != null ? booking.getCancelledBy().name() : null).refundAmount(booking.getRefundAmount()).refundStatus(booking.getRefundStatus() != null ? booking.getRefundStatus().name() : "NONE").specialRequests(booking.getSpecialRequests()).createdAt(booking.getCreatedAt()).build();
    }

    // Keep old method for admin or backward compatibility
    public static BookingResponse from(Booking booking, Room room) {
        return from(booking, room, null); // null viewer = show nothing sensitive
    }
}