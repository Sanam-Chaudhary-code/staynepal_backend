package com.sanam.roombookingsystem.service.bookingservice;

import com.sanam.roombookingsystem.dto.booking.BookingRequest;
import com.sanam.roombookingsystem.dto.booking.BookingResponse;
import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.repository.BookingRepository;
import com.sanam.roombookingsystem.repository.RoomRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;

    private static final BigDecimal PLATFORM_FEE_PERCENT = new BigDecimal("0.10");
    private static final BigDecimal TAX_PERCENT = new BigDecimal("0.13");

    @Override
    public BookingResponse createBooking(User client, BookingRequest request) {

        Room room = roomRepository.findById(request.getRoomId())
                .orElseThrow(() -> new EntityNotFoundException("Room not found"));

        if (room.getOwner().getId().equals(client.getId())) {
            throw new IllegalStateException("You cannot book your own room");
        }

        if (!room.isAvailable()) {
            throw new IllegalStateException("Room not available");
        }

        if (bookingRepository.existsOverlappingBooking(
                room,
                request.getCheckInDate(),
                request.getCheckOutDate()
        )) {
            throw new IllegalStateException("Room already booked for selected dates");
        }

        long nights = ChronoUnit.DAYS.between(
                request.getCheckInDate(),
                request.getCheckOutDate()
        );
        if (nights < 1) {
            throw new IllegalArgumentException("Invalid stay duration");
        }

        boolean isLongTerm = nights >= 28;
        BigDecimal price = isLongTerm ? room.getPricePerMonth() : room.getPricePerNight();

        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Room price not configured");
        }

        int units = isLongTerm ? (int) Math.ceil(nights / 28.0) : (int) nights;
        BigDecimal subtotal = price.multiply(BigDecimal.valueOf(units));

        BigDecimal platformFee = subtotal.multiply(PLATFORM_FEE_PERCENT)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal taxAmount = subtotal.subtract(platformFee)
                .multiply(TAX_PERCENT)
                .setScale(2, RoundingMode.HALF_UP);

        Booking booking = Booking.builder()
                .clientId(client)
                .ownerId(room.getOwner())
                .roomId(room)
                .checkInDate(request.getCheckInDate())
                .checkOutDate(request.getCheckOutDate())
                .nights((int) nights)
                .longTerm(isLongTerm)
                .guestCount(request.getGuestCount())
                .specialRequests(request.getSpecialRequests())
                .pricePerNight(isLongTerm ? null : price)
                .pricePerMonth(isLongTerm ? price : null)
                .subtotal(subtotal)
                .platformFee(platformFee)
                .taxAmount(taxAmount)
                .discount(BigDecimal.ZERO)
                .totalAmount(subtotal.add(taxAmount))
                .ownerEarnings(subtotal.subtract(platformFee))
                .paymentMethod(request.getPaymentMethod())
                .paymentStatus(Booking.PaymentStatus.PENDING)
                .refundStatus(Booking.RefundStatus.NONE)
                .status(Booking.BookingStatus.PENDING)
                .build();

        return BookingResponse.from(bookingRepository.save(booking), room, client);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long bookingId, User user) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new EntityNotFoundException("Booking not found"));

        if (!booking.getClientId().getId().equals(user.getId())
                && !booking.getOwnerId().getId().equals(user.getId())
                && user.getRole() != User.Role.ADMIN) {
            throw new AccessDeniedException("Unauthorized access");
        }

        return BookingResponse.from(booking, booking.getRoomId(), user);
    }

    @Override
    @Transactional(readOnly = true)
    public Booking getBookingEntity(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new EntityNotFoundException("Booking not found"));
    }

    @Override
    public List<BookingResponse> getBookingsByClient(User client) {
        return bookingRepository.findByClientId(client)
                .stream()
                .map(b -> BookingResponse.from(b, b.getRoomId(), client))
                .toList();
    }

    @Override
    public List<BookingResponse> getBookingsByOwner(User owner) {
        return bookingRepository.findByOwnerId(owner)
                .stream()
                .map(b -> BookingResponse.from(b, b.getRoomId(), owner))
                .toList();
    }

    @Override
    public BookingResponse cancelBooking(Long bookingId, User user) {

        Booking booking = getBookingEntity(bookingId);

        if (!booking.isCancellable()) {
            throw new IllegalStateException("Booking cannot be cancelled");
        }

        if (!booking.getClientId().getId().equals(user.getId())
                && !booking.getOwnerId().getId().equals(user.getId())) {
            throw new AccessDeniedException("Unauthorized cancellation");
        }

        booking.setStatus(Booking.BookingStatus.CANCELLED);
        booking.setCancelledAt(LocalDateTime.now());
        booking.setCancelledBy(
                booking.getClientId().getId().equals(user.getId())
                        ? Booking.CancelledBy.CLIENT
                        : Booking.CancelledBy.OWNER
        );

        if (LocalDate.now().isBefore(booking.getCheckInDate())) {
            booking.setRefundAmount(booking.getTotalAmount());
            booking.setRefundStatus(Booking.RefundStatus.PENDING);
        }

        return BookingResponse.from(bookingRepository.save(booking), booking.getRoomId(), user);
    }

    @Override
    public BookingResponse confirmBooking(Long bookingId, User owner) {

        Booking booking = getBookingEntity(bookingId);

        if (!booking.getOwnerId().getId().equals(owner.getId())) {
            throw new AccessDeniedException("Unauthorized");
        }

        if (booking.getPaymentStatus() != Booking.PaymentStatus.PAID) {
            throw new IllegalStateException("Payment not completed");
        }

        booking.setStatus(Booking.BookingStatus.CONFIRMED);
        return BookingResponse.from(bookingRepository.save(booking), booking.getRoomId(), owner);
    }

    @Override
    public BookingResponse checkIn(Long bookingId, User owner) {

        Booking booking = getBookingEntity(bookingId);

        if (!booking.getOwnerId().getId().equals(owner.getId())) {
            throw new AccessDeniedException("Unauthorized");
        }

        if (booking.getStatus() != Booking.BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Booking must be confirmed first");
        }

        booking.setStatus(Booking.BookingStatus.CHECKED_IN);
        return BookingResponse.from(bookingRepository.save(booking), booking.getRoomId(), owner);
    }

    @Override
    public BookingResponse checkOut(Long bookingId, User owner) {

        Booking booking = getBookingEntity(bookingId);

        if (!booking.getOwnerId().getId().equals(owner.getId())) {
            throw new AccessDeniedException("Unauthorized");
        }

        if (booking.getStatus() != Booking.BookingStatus.CHECKED_IN) {
            throw new IllegalStateException("Guest not checked in");
        }

        booking.setStatus(Booking.BookingStatus.CHECKED_OUT);
        return BookingResponse.from(bookingRepository.save(booking), booking.getRoomId(), owner);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookings() {
        return bookingRepository.findAll()
                .stream()
                .map(b -> BookingResponse.from(b, b.getRoomId()))
                .toList();
    }

    @Override
    public BookingResponse adminUpdateBookingStatus(Long id, Booking.BookingStatus status) {
        Booking booking = getBookingEntity(id);
        booking.setStatus(status);
        return BookingResponse.from(bookingRepository.save(booking), booking.getRoomId());
    }

    @Override
    public long countTotalBookings() {
        return bookingRepository.count();
    }

    @Override
    public long countByClientId(User client) {
        return bookingRepository.countByClientId(client);
    }

    @Override
    public long countByOwnerId(User owner) {
        return bookingRepository.countByOwnerId(owner);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getPlatformRevenue() {
        try {
            BigDecimal total = bookingRepository.sumPlatformFeeForPaidBookings();
            return total != null ? total : BigDecimal.ZERO;
        } catch (Exception e) {
            log.error("Failed to calculate platform revenue", e);
            return BigDecimal.ZERO;
        }
    }
}