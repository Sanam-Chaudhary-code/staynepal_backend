package com.sanam.roombookingsystem.repository;

import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.entity.Payment;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByGatewayTransactionId(String gatewayTransactionId);

    Optional<Payment> findByBookingAndStatus(Booking booking, Payment.PaymentStatus status);

    // FIX: Changed return type from Optional<Object> to Optional<Payment>
    Optional<Payment> findByRoomAndUserAndStatus(Room room, User owner, Payment.PaymentStatus paymentStatus);

    // Find payments by user (for user details)
    @Query("SELECT p FROM Payment p WHERE p.user.id = :userId")
    List<Payment> findByUserId(@Param("userId") Long userId);

    // Find payments by booking
    @Query("SELECT p FROM Payment p WHERE p.booking.id = :bookingId")
    List<Payment> findByBookingId(@Param("bookingId") Long bookingId);

    // Admin: All payments with filters
    @Query("SELECT p FROM Payment p " +
            "WHERE (:status IS NULL OR p.status = :status) " +
            "AND (:fromDate IS NULL OR p.createdAt >= :fromDate) " +
            "AND (:toDate IS NULL OR p.createdAt <= :toDate) " +
            "AND (:type IS NULL OR p.type = :type) " +
            "ORDER BY p.createdAt DESC")
    List<Payment> findAllPayments(
            @Param("status") Payment.PaymentStatus status, // FIX: Use enum type
            @Param("fromDate") LocalDateTime fromDate,     // FIX: Changed to LocalDateTime
            @Param("toDate") LocalDateTime toDate,         // FIX: Changed to LocalDateTime
            @Param("type") Payment.PaymentType type);      // FIX: Use enum type

    // Revenue from normal listing (300)
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.room IS NOT NULL AND p.booking IS NULL AND p.amount = 300 AND p.status = 'COMPLETED'")
    BigDecimal getNormalListingRevenue();

    // Revenue from premium listing (1000)
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.room IS NOT NULL AND p.booking IS NULL AND p.amount = 1000 AND p.status = 'COMPLETED'")
    BigDecimal getPremiumListingRevenue();

    // Revenue from location unlock (100)
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.room IS NOT NULL AND p.booking IS NULL AND p.amount = 100 AND p.status = 'COMPLETED'")
    BigDecimal getLocationUnlockRevenue();

    // Total refunded amount (from booking payments only)
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.booking IS NOT NULL AND p.status = 'REFUNDED'")
    BigDecimal getTotalRefundedAmount();
}