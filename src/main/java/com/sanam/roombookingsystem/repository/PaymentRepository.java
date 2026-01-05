package com.sanam.roombookingsystem.repository;

import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByGatewayTransactionId(String gatewayTransactionId);

    Optional<Payment> findByBookingAndStatus(Booking booking, Payment.PaymentStatus status);

    // Find payments by user (for user details)
    @Query("SELECT p FROM Payment p WHERE p.user.id = :userId")
    List<Payment> findByUserId(@Param("userId") Long userId);

    // Find payments by booking
    @Query("SELECT p FROM Payment p WHERE p.booking.id = :bookingId")
    List<Payment> findByBookingId(@Param("bookingId") Long bookingId);

    // Admin: All payments with filters
    @Query("SELECT p FROM Payment p " +
            "WHERE (:status IS NULL OR p.status = :status) " +
            "AND (:fromDate IS NULL OR p.paymentDate >= :fromDate) " +
            "AND (:toDate IS NULL OR p.paymentDate <= :toDate) " +
            "AND (:type IS NULL OR " +
            "   (:type = 'BOOKING' AND p.booking IS NOT NULL) OR " +
            "   (:type = 'LISTING' AND p.room IS NOT NULL AND p.booking IS NULL) OR " +
            "   (:type = 'UNLOCK' AND p.amount = 100)) " +
            "ORDER BY p.paymentDate DESC")
    List<Payment> findAllPayments(
            @Param("status") String status,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("type") String type);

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