package com.sanam.roombookingsystem.controller.admin;

import com.sanam.roombookingsystem.dto.admin.AdminRoomResponse;
import com.sanam.roombookingsystem.dto.booking.BookingResponse;
import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.service.adminservice.AdminService;
import com.sanam.roombookingsystem.service.bookingservice.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/rooms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminRoomController {

    private final AdminService adminService;
    private final BookingService bookingService;

    @GetMapping("/bookings")
    public ResponseEntity<List<BookingResponse>> getAllBookings() {
        return ResponseEntity.ok(bookingService.getAllBookings());
    }

    @PatchMapping("/bookings/{bookingId}/status")
    public ResponseEntity<BookingResponse> adminUpdateBookingStatus(
            @PathVariable Long bookingId,
            @RequestBody Map<String, String> request) {

        Booking.BookingStatus status = Booking.BookingStatus.valueOf(request.get("status").toUpperCase());
        return ResponseEntity.ok(bookingService.adminUpdateBookingStatus(bookingId, status));
    }

    @GetMapping("/pending")
    public ResponseEntity<List<AdminRoomResponse>> getPendingRooms() {
        return ResponseEntity.ok(adminService.getPendingRooms());
    }

    @GetMapping("/reported")
    public ResponseEntity<List<AdminRoomResponse>> getReportedRooms() {
        return ResponseEntity.ok(adminService.getReportedRooms());
    }

    @PostMapping("/{roomId}/approve")
    public ResponseEntity<String> approveRoom(@PathVariable Long roomId) {
        adminService.approveRoom(roomId);
        return ResponseEntity.ok("Room approved successfully");
    }

    @PostMapping("/{roomId}/reject")
    public ResponseEntity<String> rejectRoom(
            @PathVariable Long roomId,
            @RequestBody Map<String, String> request) {

        String reason = request.getOrDefault("reason", "Not meeting standards");
        adminService.rejectRoom(roomId, reason);
        return ResponseEntity.ok("Room rejected: " + reason);
    }

    @DeleteMapping("/{roomId}")
    public ResponseEntity<String> deleteRoom(@PathVariable Long roomId) {
        adminService.deleteRoom(roomId);
        return ResponseEntity.ok("Room deleted permanently");
    }

    @GetMapping("/search")
    public ResponseEntity<List<AdminRoomResponse>> searchRooms(@RequestParam String q) {
        return ResponseEntity.ok(adminService.searchRooms(q));
    }

    @PostMapping("/{id}/block")
    public ResponseEntity<String> blockRoom(@PathVariable Long id, @RequestBody Map<String, String> request) {
        adminService.blockRoom(id, request.get("reason"));
        return ResponseEntity.ok("Room blocked");
    }

    @PostMapping("/{id}/unblock")
    public ResponseEntity<String> unblockRoom(@PathVariable Long id) {
        adminService.unblockRoom(id);
        return ResponseEntity.ok("Room unblocked");
    }
}