package com.sanam.roombookingsystem.controller.admin;

import com.sanam.roombookingsystem.dto.admin.AdminReportResponse;
import com.sanam.roombookingsystem.service.adminservice.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminReportController {

    private final AdminService adminService;

    @GetMapping
    public ResponseEntity<List<AdminReportResponse>> getPendingReports() {
        return ResponseEntity.ok(adminService.getPendingReports());
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<String> resolveReport(@PathVariable Long id, @RequestBody Map<String, String> request) {
        adminService.resolveReport(id, request.get("resolutionNote"), request.get("status"));
        return ResponseEntity.ok("Report resolved");
    }
}