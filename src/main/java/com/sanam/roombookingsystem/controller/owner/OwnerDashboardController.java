package com.sanam.roombookingsystem.controller.owner;

import com.sanam.roombookingsystem.dto.owner.DashboardStats;
import com.sanam.roombookingsystem.dto.owner.OwnerRoomResponse;
import com.sanam.roombookingsystem.dto.owner.RoomStatusCount;
import com.sanam.roombookingsystem.dto.shared.ApiResponse;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.service.authservice.AuthService; // ← ADD THIS
import com.sanam.roombookingsystem.service.ownerservice.OwnerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/owner-dashboard")
@PreAuthorize("hasRole('OWNER')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Owner Dashboard", description = "Owner dashboard management APIs")
@RequiredArgsConstructor
public class OwnerDashboardController {

    private final OwnerService ownerService;
    private final AuthService authService;

    @Operation(summary = "Get owner dashboard statistics")
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<DashboardStats>> getDashboardStats() {
        var owner = authService.getCurrentAuthenticatedUser();
        DashboardStats stats = ownerService.getOwnerStats(owner.getEmail());
        return ResponseEntity.ok(ApiResponse.success("Dashboard stats retrieved successfully", stats));
    }

    @Operation(summary = "Get all rooms owned by current user")
    @GetMapping("/rooms")
    public ResponseEntity<ApiResponse<List<OwnerRoomResponse>>> getMyRooms() {
        var owner = authService.getCurrentAuthenticatedUser();
        List<OwnerRoomResponse> rooms = ownerService.getOwnerRooms(owner.getEmail());
        return ResponseEntity.ok(ApiResponse.success("Rooms retrieved successfully", rooms));
    }

    @Operation(summary = "Get room status distribution counts")
    @GetMapping("/rooms/status-counts")
    public ResponseEntity<ApiResponse<List<RoomStatusCount>>> getRoomStatusCounts() {
        var owner = authService.getCurrentAuthenticatedUser();
        List<RoomStatusCount> statusCounts = ownerService.getRoomStatusCounts(owner.getEmail());
        return ResponseEntity.ok(ApiResponse.success("Room status counts retrieved successfully", statusCounts));
    }

    @Operation(summary = "Get rooms by specific status")
    @GetMapping("/rooms/status/{status}")
    public ResponseEntity<ApiResponse<List<OwnerRoomResponse>>> getRoomsByStatus(
            @PathVariable Room.ListingStatus status) {

        var owner = authService.getCurrentAuthenticatedUser();
        List<OwnerRoomResponse> rooms = ownerService.getRoomsByStatus(owner.getEmail(), status);
        return ResponseEntity.ok(ApiResponse.success("Rooms retrieved successfully", rooms));
    }

    @Operation(summary = "Get rooms needing attention")
    @GetMapping("/rooms/needing-attention")
    public ResponseEntity<ApiResponse<List<OwnerRoomResponse>>> getRoomsNeedingAttention() {
        var owner = authService.getCurrentAuthenticatedUser();
        List<OwnerRoomResponse> rooms = ownerService.getRoomsNeedingAttention(owner.getEmail());
        return ResponseEntity.ok(ApiResponse.success("Rooms needing attention retrieved successfully", rooms));
    }

    @Operation(summary = "Get available rooms")
    @GetMapping("/rooms/available")
    public ResponseEntity<ApiResponse<List<OwnerRoomResponse>>> getAvailableRooms() {
        var owner = authService.getCurrentAuthenticatedUser();
        List<OwnerRoomResponse> rooms = ownerService.getAvailableRooms(owner.getEmail());
        return ResponseEntity.ok(ApiResponse.success("Available rooms retrieved successfully", rooms));
    }

    @Operation(summary = "Get occupied rooms")
    @GetMapping("/rooms/occupied")
    public ResponseEntity<ApiResponse<List<OwnerRoomResponse>>> getOccupiedRooms() {
        var owner = authService.getCurrentAuthenticatedUser();
        List<OwnerRoomResponse> rooms = ownerService.getOccupiedRooms(owner.getEmail());
        return ResponseEntity.ok(ApiResponse.success("Occupied rooms retrieved successfully", rooms));
    }
}