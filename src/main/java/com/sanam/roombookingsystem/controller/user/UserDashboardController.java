package com.sanam.roombookingsystem.controller.user;

import com.sanam.roombookingsystem.dto.booking.BookingResponse;
import com.sanam.roombookingsystem.dto.room.RoomResponse;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.service.authservice.AuthService;
import com.sanam.roombookingsystem.service.bookingservice.BookingService;
import com.sanam.roombookingsystem.service.roomservice.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('USER','OWNER')")
public class UserDashboardController {

    private final RoomService roomService;
    private final BookingService bookingService;
    private final AuthService authService;

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        User user = authService.getCurrentAuthenticatedUser();
        Map<String, Object> stats = new HashMap<>();

        boolean isOwner = user.getRole() == User.Role.OWNER;

        long totalRooms = 0;
        long pendingRooms = 0;
        long approvedRooms = 0;

        if (isOwner) {
            totalRooms = roomService.countByOwnerId(user.getId());
            pendingRooms = roomService.countPendingByOwner(user.getId());
            approvedRooms = roomService.countApprovedByOwner(user.getId());
        }

        long totalBookingsAsClient = bookingService.countByClientId(user);
        long totalBookingsAsOwner = isOwner ? bookingService.countByOwnerId(user) : 0;

        stats.put("totalRooms", totalRooms);
        stats.put("pendingRooms", pendingRooms);
        stats.put("approvedRooms", approvedRooms);
        stats.put("totalBookingsAsClient", totalBookingsAsClient);
        stats.put("totalBookingsAsOwner", totalBookingsAsOwner);

        stats.put("role", user.getRole().name());
        stats.put("isOwner", isOwner);
        stats.put("hasPendingRoleRequest", Boolean.TRUE.equals(user.getRoleChangeRequested()));
        stats.put("requestedRole", user.getRequestedRole() != null ? user.getRequestedRole().name() : null);
        stats.put("isVerified", Boolean.TRUE.equals(user.getIsVerified()));
        stats.put("profileComplete", isProfileComplete(user));

        return ResponseEntity.ok(stats);
    }

    private boolean isProfileComplete(User user) {
        return user.getFirstName() != null &&
                user.getLastName() != null &&
                user.getPhone() != null &&
                user.getAddress() != null &&
                user.getCity() != null &&
                user.getState() != null;
    }

    @GetMapping("/my-rooms")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<List<RoomResponse>> getMyRooms() {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(roomService.getRoomsByOwner(user.getEmail()));
    }

    @GetMapping("/my-bookings")
    public ResponseEntity<List<BookingResponse>> getMyBookings() {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(bookingService.getBookingsByClient(user));
    }

    @GetMapping("/owner-bookings")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<List<BookingResponse>> getOwnerBookings() {
        User user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(bookingService.getBookingsByOwner(user));
    }
}