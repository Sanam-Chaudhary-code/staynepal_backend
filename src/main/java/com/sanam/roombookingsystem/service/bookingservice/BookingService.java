package com.sanam.roombookingsystem.service.bookingservice;

import com.sanam.roombookingsystem.dto.booking.BookingRequest;
import com.sanam.roombookingsystem.dto.booking.BookingResponse;
import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.entity.User;

import java.math.BigDecimal;
import java.util.List;

public interface BookingService {
    BookingResponse createBooking(User client, BookingRequest request);

    BookingResponse getBookingById(Long bookingId, User user);

    List<BookingResponse> getBookingsByClient(User client);

    List<BookingResponse> getBookingsByOwner(User owner);

    Booking getBookingEntity(Long bookingId);

    BookingResponse cancelBooking(Long bookingId, User user);

    long countByClientId(User client);

    BookingResponse confirmBooking(Long bookingId, User owner);

    BookingResponse checkIn(Long bookingId, User owner);

    BookingResponse checkOut(Long bookingId, User owner);

    List<BookingResponse> getAllBookings();

    BookingResponse adminUpdateBookingStatus(Long id, Booking.BookingStatus status);

    long countTotalBookings();

    BigDecimal getPlatformRevenue();

    long countByOwnerId(User owner);
}