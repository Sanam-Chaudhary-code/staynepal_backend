package com.sanam.roombookingsystem.controller.admin;

import com.sanam.roombookingsystem.dto.admin.AdminStatsResponse;
import com.sanam.roombookingsystem.service.adminservice.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN') and principal.enabled")
public class AdminDashboardController {

    private final AdminService adminService;

    // Booking-specific stats for admin dashboard
    @GetMapping
    public ResponseEntity<AdminStatsResponse> getBookingStats() {
        return ResponseEntity.ok(adminService.getDashboardStats());
    }
}
