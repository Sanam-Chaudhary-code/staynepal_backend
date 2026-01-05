package com.sanam.roombookingsystem.controller.admin;

import com.sanam.roombookingsystem.dto.admin.AdminPaymentResponse;
import com.sanam.roombookingsystem.service.adminservice.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/payments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPaymentController {

    private final AdminService adminService;

    @GetMapping
    public ResponseEntity<List<AdminPaymentResponse>> getAllPayments(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) String type) {

        return ResponseEntity.ok(adminService.getAllPayments(status, fromDate, toDate, type));
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<String> manualRefund(@PathVariable Long id) {
        adminService.manualRefund(id);
        return ResponseEntity.ok("Refund initiated");
    }
}