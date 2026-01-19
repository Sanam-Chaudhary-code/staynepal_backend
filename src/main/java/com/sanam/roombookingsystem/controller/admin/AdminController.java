package com.sanam.roombookingsystem.controller.admin;

import com.sanam.roombookingsystem.dto.admin.AdminPendingOwnerResponse;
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
@RequestMapping("/api/admin/")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') and principal.enabled")
public class AdminController {

    private final AdminService adminService;
    private final BookingService bookingService;

    // ==== USER MANAGEMENT ====
//    @GetMapping("/users/all")
//    public ResponseEntity<List<AdminPendingOwnerResponse>> getAllUsers() {
//        return ResponseEntity.ok(adminService.getAllUsers());
//    }
//
//    @GetMapping("/users/pending-owners")
//    public ResponseEntity<List<AdminPendingOwnerResponse>> getPendingOwnerRequests() {
//        return ResponseEntity.ok(adminService.getPendingOwnerRequests());
//    }
//
//    @PostMapping("/users/{userId}/approve-owner")
//    public ResponseEntity<String> approveOwner(@PathVariable Long userId) {
//        adminService.approveOwnerRequest(userId);
//        return ResponseEntity.ok("Owner request approved successfully");
//    }
//
//    @PostMapping("/users/{userId}/reject")
//    public ResponseEntity<String> rejectOwner(@PathVariable Long userId) {
//        adminService.rejectOwnerRequest(userId);
//        return ResponseEntity.ok("Owner Request Rejected");
//    }

    // ==== ROOM MANAGEMENT ====
//    @GetMapping("/rooms/pending")
//    public ResponseEntity<List<AdminRoomResponse>> getPendingRooms() {
//        return ResponseEntity.ok(adminService.getPendingRooms());
//    }
//
//    @GetMapping("/rooms/reported")
//    public ResponseEntity<List<AdminRoomResponse>> getReportedRooms() {
//        return ResponseEntity.ok(adminService.getReportedRooms());
//    }
//
//    @PostMapping("/rooms/{roomId}/approve")
//    public ResponseEntity<String> approveRoom(@PathVariable Long roomId) {
//        adminService.approveRoom(roomId);
//        return ResponseEntity.ok("Room approved successfully");
//    }
//
//    @PostMapping("/rooms/{roomId}/reject")
//    public ResponseEntity<String> rejectRoom(@PathVariable Long roomId) {
//        adminService.rejectRoom(roomId);
//        return ResponseEntity.ok("Room rejected");
//    }
//
//    @DeleteMapping("/rooms/{roomId}")
//    public ResponseEntity<String> deleteRoom(@PathVariable Long roomId) {
//        adminService.deleteRoom(roomId);
//        return ResponseEntity.ok("Room deleted permanently");
//    }

    // ==== BOOKING MANAGEMENT (Admin Only) ====
//    @GetMapping("/bookings")
//    public ResponseEntity<List<BookingResponse>> getAllBookings() {
//        return ResponseEntity.ok(bookingService.getAllBookings());
//    }
//
//    @PatchMapping("/bookings/{bookingId}/status")
//    public ResponseEntity<BookingResponse> adminUpdateBookingStatus(
//            @PathVariable Long bookingId,
//            @RequestBody Map<String, String> request) {
//
//        Booking.BookingStatus status = Booking.BookingStatus.valueOf(request.get("status").toUpperCase());
//        return ResponseEntity.ok(bookingService.adminUpdateBookingStatus(bookingId, status));
//    }
}
