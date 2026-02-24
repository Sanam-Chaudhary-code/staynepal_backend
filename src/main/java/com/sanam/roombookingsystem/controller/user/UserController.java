package com.sanam.roombookingsystem.controller.user;

import com.sanam.roombookingsystem.dto.room.RoomResponse;
import com.sanam.roombookingsystem.dto.user.ChangePasswordRequest;
import com.sanam.roombookingsystem.dto.user.UpdateProfileRequest;
import com.sanam.roombookingsystem.dto.user.UserResponse;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.service.authservice.AuthService; // ← ADD THIS
import com.sanam.roombookingsystem.service.userservice.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('USER','OWNER')")
public class UserController {

    private final UserService userService;
    private final AuthService authService;

    // ==================================
    // GET: My Profile
    // ==================================
    @GetMapping("/me")
    public ResponseEntity<UserResponse> getProfile() {
        var user = authService.getCurrentAuthenticatedUser();
        return ResponseEntity.ok(UserResponse.from(user));
    }

    // =======================================================
    // PATCH: Update Profile (name, address, city, state, image)
    // =======================================================
    @PostMapping(value = "/me", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    public ResponseEntity<UserResponse> updateProfile(
            @Valid @RequestPart("data") UpdateProfileRequest request,
            @RequestPart(value = "imageFile", required = false) MultipartFile imageFile) throws IOException {

        var user = authService.getCurrentAuthenticatedUser();
        User updated = userService.updateProfile(user.getId(), request, imageFile);
        return ResponseEntity.ok(UserResponse.from(updated));
    }

    // ==================================
    // POST: Change Password
    // ==================================
    @PostMapping("/me/password")
    public ResponseEntity<String> changePassword(
            @Valid @RequestBody ChangePasswordRequest request) {

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            return ResponseEntity.badRequest().body("New passwords do not match");
        }

        var user = authService.getCurrentAuthenticatedUser();
        userService.changePassword(user.getId(), request.getOldPassword(), request.getNewPassword());
        return ResponseEntity.ok("Password changed successfully");
    }

    // ================================
    // POST: Request to Become Owner
    // ================================
    @PostMapping("/me/request-owner")
    public ResponseEntity<String> requestOwnerRole() {
        var user = authService.getCurrentAuthenticatedUser();

        if (user.getRole() == User.Role.OWNER) {
            return ResponseEntity.badRequest().body("You are already an owner");
        }

        userService.requestRoleChange(user.getId(), User.Role.OWNER);
        return ResponseEntity.ok("Owner request sent. Awaiting admin approval.");
    }

    // ==============================
    // GET: Public Profile (for room detail page) - No auth needed beyond token
    // ==============================
    @GetMapping("/{userId}")
    public ResponseEntity<UserResponse> getPublicProfile(@PathVariable Long userId) {
        User user = userService.getUserById(userId);
        return ResponseEntity.ok(UserResponse.from(user));
    }

    // =========================
    // SAVE ROOM
    // =========================
    @PostMapping("/me/saved/{roomId}")
    public ResponseEntity<String> saveRoom(@PathVariable Long roomId) {
        User user = authService.getCurrentAuthenticatedUser();
        userService.saveRoom(user.getId(), roomId);
        return ResponseEntity.ok("Room saved successfully");
    }

    // =========================
    // REMOVE SAVED ROOM
    // =========================
    @DeleteMapping("/me/saved/{roomId}")
    public ResponseEntity<String> removeSavedRoom(@PathVariable Long roomId) {
        User user = authService.getCurrentAuthenticatedUser();
        userService.removeSavedRoom(user.getId(), roomId);
        return ResponseEntity.ok("Room removed from saved list");
    }

    // =========================
    // GET SAVED ROOMS
    // =========================
    @GetMapping("/me/saved")
    public ResponseEntity<List<RoomResponse>> getSavedRooms() {
        User user = authService.getCurrentAuthenticatedUser();

        return ResponseEntity.ok(
                userService.getSavedRooms(user.getId())
                        .stream()
                        .map(RoomResponse::from)
                        .toList()
        );
    }
}