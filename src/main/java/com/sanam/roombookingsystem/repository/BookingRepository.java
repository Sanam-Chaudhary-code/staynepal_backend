package com.sanam.roombookingsystem.repository;

import com.sanam.roombookingsystem.dto.booking.BookingResponse;
import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByClientId(User clientId);
    List<Booking> findByOwnerId(User ownerId);

    long countByClientId(User clientId);
    long countByOwnerId(User ownerId);
    long countByStatus(Booking.BookingStatus status);

    @Query("SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END " +
            "FROM Booking b " +
            "WHERE b.roomId = :room " +
            "AND b.status IN ('PENDING', 'CONFIRMED', 'CHECKED_IN') " +
            "AND b.checkInDate <= :checkOutDate " +
            "AND b.checkOutDate >= :checkInDate")
    boolean existsOverlappingBooking(@Param("room") Room room,
                                     @Param("checkInDate") LocalDate checkInDate,
                                     @Param("checkOutDate") LocalDate checkOutDate);

    // === ADMIN SEARCH ===
    @Query("SELECT b FROM Booking b WHERE " +
            "(:fromDate IS NULL OR b.checkInDate >= :fromDate) AND " +
            "(:toDate IS NULL OR b.checkOutDate <= :toDate) AND " +
            "(:status IS NULL OR b.status = :status) AND " +
            "(:userId IS NULL OR b.clientId.id = :userId OR b.ownerId.id = :userId) AND " +
            "(:roomId IS NULL OR b.roomId.id = :roomId)")
    List<Booking> searchBookings(
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("status") Booking.BookingStatus status,
            @Param("userId") Long userId,
            @Param("roomId") Long roomId);

    @Query("SELECT COALESCE(SUM(b.platformFee), 0) " +
            "FROM Booking b " +
            "WHERE b.paymentStatus = com.sanam.roombookingsystem.entity.Booking.PaymentStatus.PAID")
    BigDecimal sumPlatformFeeForPaidBookings();
}