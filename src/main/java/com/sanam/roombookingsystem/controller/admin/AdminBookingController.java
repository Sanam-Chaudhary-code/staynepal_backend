package com.sanam.roombookingsystem.controller.admin;

import com.sanam.roombookingsystem.dto.admin.AdminBookingDetailsResponse;
import com.sanam.roombookingsystem.dto.booking.BookingResponse;
import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.repository.BookingRepository;
import com.sanam.roombookingsystem.service.adminservice.AdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/bookings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Slf4j
public class AdminBookingController {

    private final AdminService adminService;
    private final BookingRepository bookingRepository;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id,desc") String sort) {

        try {
            String[] sortParts = sort.split(",");
            String sortField = sortParts[0].trim();
            Sort.Direction direction = sortParts.length > 1 && sortParts[1].trim().equalsIgnoreCase("asc")
                    ? Sort.Direction.ASC : Sort.Direction.DESC;

            Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortField));

            Page<Booking> bookingPage = bookingRepository.findAll(pageable);

            List<BookingResponse> content = bookingPage.getContent().stream()
                    .map(booking -> BookingResponse.from(booking, booking.getRoomId()))
                    .collect(Collectors.toList());

            Map<String, Object> response = new HashMap<>();
            response.put("content", content);
            response.put("page", bookingPage.getNumber());
            response.put("size", bookingPage.getSize());
            response.put("totalElements", bookingPage.getTotalElements());
            response.put("totalPages", bookingPage.getTotalPages());
            response.put("last", bookingPage.isLast());

            // Log for audit (use your logAdminAction if needed)
            log.info("Admin fetched all bookings - page: {}, size: {}, sort: {}", page, size, sort);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to fetch bookings", e);
            throw new RuntimeException("Error fetching bookings: " + e.getMessage());
        }
    }

    @GetMapping("/search")
    public ResponseEntity<List<BookingResponse>> searchBookings(
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) Booking.BookingStatus status,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Long roomId) {

        return ResponseEntity.ok(adminService.searchBookings(fromDate, toDate, status, userId, roomId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdminBookingDetailsResponse> getBookingTimeline(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.getBookingTimeline(id));
    }

    @PostMapping("/{id}/force-cancel")
    public ResponseEntity<String> forceCancel(@PathVariable Long id) {
        adminService.forceCancelBooking(id);
        return ResponseEntity.ok("Booking cancelled");
    }
}