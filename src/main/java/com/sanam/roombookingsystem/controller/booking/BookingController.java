package com.sanam.roombookingsystem.controller.booking;

import com.sanam.roombookingsystem.dto.booking.BookingRequest;
import com.sanam.roombookingsystem.dto.booking.BookingResponse;
import com.sanam.roombookingsystem.dto.payment.PaymentResponse;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.service.authservice.AuthService;
import com.sanam.roombookingsystem.service.bookingservice.BookingService;
import com.sanam.roombookingsystem.service.paymentservice.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('USER','OWNER')")
public class BookingController {

    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final AuthService authService;

    // =========================
    // CREATE BOOKING (USER)
    // =========================
    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(
            @Valid @RequestBody BookingRequest request
    ) {
        User client = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(bookingService.createBooking(client, request));
    }

    // =========================
    // INITIATE BOOKING PAYMENT (CLIENT)
    // =========================
    @PostMapping("/{bookingId}/initiate-payment")
    public ResponseEntity<PaymentResponse> initiateBookingPayment(
            @PathVariable Long bookingId,
            @RequestParam String returnUrl
    ) throws InterruptedException {
        User client = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(
                paymentService.initiateBookingPayment(bookingId, returnUrl, client)
        );
    }

    // =========================
    // GET MY BOOKINGS (USER)
    // =========================
    @GetMapping("/my-bookings")
    public ResponseEntity<List<BookingResponse>> getMyBookings() {
        User client = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(bookingService.getBookingsByClient(client));
    }

    // =========================
    // GET OWNER BOOKINGS (OWNER)
    // =========================
    @GetMapping("/owner-bookings")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<List<BookingResponse>> getOwnerBookings() {
        User owner = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(bookingService.getBookingsByOwner(owner));
    }

    // =========================
    // GET SINGLE BOOKING
    // =========================
    @GetMapping("/{bookingId}")
    public ResponseEntity<BookingResponse> getBooking(@PathVariable Long bookingId) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(bookingService.getBookingById(bookingId, user));
    }

    // =========================
    // CANCEL BOOKING
    // =========================
    @PostMapping("/{bookingId}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(@PathVariable Long bookingId) {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(bookingService.cancelBooking(bookingId, user));
    }

    // =========================
    // OWNER ACTIONS
    // =========================
    @PostMapping("/{bookingId}/confirm")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<BookingResponse> confirmBooking(@PathVariable Long bookingId) {
        User owner = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(bookingService.confirmBooking(bookingId, owner));
    }

    @PostMapping("/{bookingId}/check-in")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<BookingResponse> checkIn(@PathVariable Long bookingId) {
        User owner = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(bookingService.checkIn(bookingId, owner));
    }

    @PostMapping("/{bookingId}/check-out")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<BookingResponse> checkOut(@PathVariable Long bookingId) {
        User owner = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(bookingService.checkOut(bookingId, owner));
    }
}