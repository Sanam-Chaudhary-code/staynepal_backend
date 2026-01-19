package com.sanam.roombookingsystem.controller.admin;

import com.sanam.roombookingsystem.dto.admin.AdminPendingOwnerResponse;
import com.sanam.roombookingsystem.dto.admin.AdminUserDetailsResponse;
import com.sanam.roombookingsystem.service.adminservice.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminService adminService;

    @GetMapping("/all")
    public ResponseEntity<List<AdminPendingOwnerResponse>> getAllUsers() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @GetMapping("/pending-owners")
    public ResponseEntity<List<AdminPendingOwnerResponse>> getPendingOwnerRequests() {
        return ResponseEntity.ok(adminService.getPendingOwnerRequests());
    }

    @PostMapping("/{userId}/approve-owner")
    public ResponseEntity<String> approveOwner(@PathVariable Long userId) {
        adminService.approveOwnerRequest(userId);
        return ResponseEntity.ok("Owner request approved successfully");
    }

    @PostMapping("/{userId}/reject")
    public ResponseEntity<String> rejectOwner(@PathVariable Long userId) {
        adminService.rejectOwnerRequest(userId);
        return ResponseEntity.ok("Owner Request Rejected");
    }

    @GetMapping("/search")
    public ResponseEntity<List<AdminUserDetailsResponse>> searchUsers(@RequestParam String q) {
        return ResponseEntity.ok(adminService.searchUsers(q));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdminUserDetailsResponse> getUserDetails(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.getUserDetails(id));
    }

    @PostMapping("/{id}/ban")
    public ResponseEntity<String> banUser(@PathVariable Long id) {
        adminService.banUser(id);
        return ResponseEntity.ok("User banned");
    }

    @PostMapping("/{id}/unban")
    public ResponseEntity<String> unbanUser(@PathVariable Long id) {
        adminService.unbanUser(id);
        return ResponseEntity.ok("User unbanned");
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<String> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> request) {
        adminService.adminResetPassword(id, request.get("newPassword"));
        return ResponseEntity.ok("Password reset");
    }
}