package com.sanam.roombookingsystem.controller.admin;

import com.sanam.roombookingsystem.dto.admin.AdminBookingDetailsResponse;
import com.sanam.roombookingsystem.dto.booking.BookingResponse;
import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.service.adminservice.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/bookings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminBookingController {

    private final AdminService adminService;

    @GetMapping("/search")
    public ResponseEntity<List<BookingResponse>> searchBookings(
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) Booking.BookingStatus status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long roomId) {

        return ResponseEntity.ok(adminService.searchBookings(fromDate, toDate, status, userId, roomId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdminBookingDetailsResponse> getBookingTimeline(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.getBookingTimeline(id));
    }

    @PostMapping("/{id}/force-cancel")
    public ResponseEntity<String> forceCancel(@PathVariable Long id) {
        adminService.forceCancelBooking(id);
        return ResponseEntity.ok("Booking cancelled");
    }
}