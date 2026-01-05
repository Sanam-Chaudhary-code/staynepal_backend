package com.sanam.roombookingsystem.controller.admin;

import com.sanam.roombookingsystem.dto.admin.AdminRoomResponse;
import com.sanam.roombookingsystem.service.adminservice.AdminService;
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