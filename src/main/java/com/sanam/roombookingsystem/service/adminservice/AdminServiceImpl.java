package com.sanam.roombookingsystem.service.adminservice;

import com.sanam.roombookingsystem.dto.admin.*;
import com.sanam.roombookingsystem.dto.booking.BookingResponse;
import com.sanam.roombookingsystem.entity.*;
import com.sanam.roombookingsystem.mapper.AdminRoomMapper;
import com.sanam.roombookingsystem.repository.*;
import com.sanam.roombookingsystem.service.authservice.AuthService;
import com.sanam.roombookingsystem.service.bookingservice.BookingService;
import com.sanam.roombookingsystem.service.paymentservice.KhaltiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminServiceImpl implements AdminService {

    // ==========================
    // DEPENDENCIES
    // ==========================
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final ReportRepository reportRepository;
    private final AuditLogRepository auditLogRepository;

    private final BookingService bookingService;
    private final AdminRoomMapper adminRoomMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final KhaltiService khaltiService;

    // =====================================================================
    // 1. USER MANAGEMENT
    // =====================================================================

    @Override
    public List<AdminPendingOwnerResponse> getAllUsers() {
        return userRepository.findAll()
                .stream().map(AdminPendingOwnerResponse::from).toList();
    }

    @Override
    public List<AdminPendingOwnerResponse> getPendingOwnerRequests() {
        return userRepository.findByRoleChangeRequestedTrue()
                .stream()
                .filter(user -> Boolean.TRUE.equals(user.getRoleChangeRequested()))
                .filter(user -> user.getRequestedRole() == User.Role.OWNER)
                .map(AdminPendingOwnerResponse::from).toList();
    }

    @Override
    @Transactional
    public void approveOwnerRequest(Long userId) {
        User user = getUser(userId);
        user.approveRoleChange();
        userRepository.save(user);
        logAdminAction(getCurrentAdmin(), "OWNER_REQUEST_APPROVED", "User", userId, "Approved owner role request");
    }

    @Override
    @Transactional
    public void rejectOwnerRequest(Long userId) {
        User user = getUser(userId);
        user.rejectRoleChange();
        userRepository.save(user);
        logAdminAction(getCurrentAdmin(), "OWNER_REQUEST_REJECTED", "User", userId, "Rejected owner role request");
    }

    @Override
    @Transactional
    public void banUser(Long userId) {
        User user = getUser(userId);
        user.setIsActive(false);
        userRepository.save(user);
        logAdminAction(getCurrentAdmin(), "USER_BANNED", "User", userId, "User account banned");
    }

    @Override
    @Transactional
    public void unbanUser(Long userId) {
        User user = getUser(userId);
        user.setIsActive(true);
        userRepository.save(user);
        logAdminAction(getCurrentAdmin(), "USER_UNBANNED", "User", userId, "User account unbanned");
    }

    @Override
    public List<AdminUserDetailsResponse> searchUsers(String q) {
        return userRepository.searchUsers(q).stream().map(AdminUserDetailsResponse::from) // lightweight version
                .collect(Collectors.toList());
    }

    @Override
    public AdminUserDetailsResponse getUserDetails(Long userId) {
        User user = getUser(userId);

        List<Booking> bookings = bookingRepository.findByClientId(user);
        List<Room> rooms = roomRepository.findByOwner(user);
        List<Payment> payments = paymentRepository.findByUserId(userId);

        return AdminUserDetailsResponse.from(user, bookings, rooms, payments);
    }

    @Override
    @Transactional
    public void adminResetPassword(Long userId, String newPassword) {
        User user = getUser(userId);
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        logAdminAction(getCurrentAdmin(), "USER_PASSWORD_RESET", "User", userId, "Admin forced password reset");
    }

    // =====================================================================
    // 2. ROOM MANAGEMENT & MODERATION
    // =====================================================================

    @Override
    public List<AdminRoomResponse> getPendingRooms() {
        return roomRepository.findAllByListingStatus(Room.ListingStatus.PENDING_PAYMENT).stream().map(adminRoomMapper::toAdminResponse).toList();
    }

    @Override
    public List<AdminRoomResponse> getReportedRooms() {
        return roomRepository.findByIsReportedTrue()
                .stream().map(adminRoomMapper::toAdminResponse).toList();
    }

    @Override
    @Transactional
    public void approveRoom(Long roomId) {
        Room room = getRoom(roomId);
        room.setListingStatus(Room.ListingStatus.APPROVED);
        room.setAdminVerified(true);
        roomRepository.save(room);
        logAdminAction(getCurrentAdmin(), "ROOM_APPROVED", "Room", roomId, "Room listing approved");
    }

    @Override
    @Transactional
    public void rejectRoom(Long roomId, String reason) {
        Room room = getRoom(roomId);
        room.setListingStatus(Room.ListingStatus.REJECTED);
        roomRepository.save(room);

        // Log with reason for audit trail
        logAdminAction(getCurrentAdmin(), "ROOM_REJECTED", "Room", roomId,
                "Room listing rejected. Reason: " + reason);
    }

    @Override
    @Transactional
    public void deleteRoom(Long roomId) {
        Room room = getRoom(roomId);
        room.setDeleted(true); // soft delete
        roomRepository.save(room);
        logAdminAction(getCurrentAdmin(), "ROOM_DELETED", "Room", roomId, "Room permanently deleted");
    }

    @Override
    public List<AdminRoomResponse> searchRooms(String q) {
        return roomRepository.searchRooms(q).stream().map(AdminRoomResponse::from).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void blockRoom(Long roomId, String reason) {
        Room room = getRoom(roomId);
        room.setListingStatus(Room.ListingStatus.BLOCKED);
        room.setBlockedReason(reason);
        roomRepository.save(room);
        logAdminAction(getCurrentAdmin(), "ROOM_BLOCKED", "Room", roomId, "Blocked: " + reason);
    }

    @Override
    @Transactional
    public void unblockRoom(Long roomId) {
        Room room = getRoom(roomId);
        room.setListingStatus(Room.ListingStatus.APPROVED);
        room.setBlockedReason(null);
        roomRepository.save(room);
        logAdminAction(getCurrentAdmin(), "ROOM_UNBLOCKED", "Room", roomId, "Room unblocked");
    }

    // =====================================================================
    // 3. BOOKING MANAGEMENT
    // =====================================================================

    @Override
    public Page<Booking> getAllBookings(Pageable pageable) {
        return bookingRepository.findAll(pageable);
    }

    @Override
    public List<BookingResponse> searchBookings(LocalDate fromDate, LocalDate toDate, Booking.BookingStatus status, Long userId, Long roomId) {
        List<Booking> bookings = bookingRepository.searchBookings(fromDate, toDate, status, userId, roomId);
        return bookings.stream()
                .map(booking -> BookingResponse.from(booking, booking.getRoomId())).collect(Collectors.toList());
    }

    @Override
    public AdminBookingDetailsResponse getBookingTimeline(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        List<Payment> payments = paymentRepository.findByBookingId(bookingId);
        List<AuditLog> logs = auditLogRepository.findByTargetEntityAndTargetId("Booking", bookingId);

        return AdminBookingDetailsResponse.from(booking, payments, logs);
    }

    @Override
    @Transactional
    public void forceCancelBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        logAdminAction(getCurrentAdmin(), "BOOKING_FORCE_CANCELLED", "Booking", bookingId, "Admin force-cancelled booking");
    }

    // =====================================================================
    // 4. PAYMENT & REVENUE MANAGEMENT
    // =====================================================================

    @Override
    public List<AdminPaymentResponse> getAllPayments(Payment.PaymentStatus status, LocalDateTime fromDate, LocalDateTime toDate, Payment.PaymentType type) {
        return paymentRepository.findAllPayments(status, fromDate, toDate, type)
                .stream()
                .map(AdminPaymentResponse::from).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void manualRefund(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId).
                orElseThrow(() -> new RuntimeException("Payment not found"));

        boolean success = khaltiService.initiateRefund(payment.getGatewayTransactionId(), payment.getAmount().multiply(BigDecimal.valueOf(100)).longValueExact(), payment.getUser().getPhone());

        if (success) {
            payment.setStatus(Payment.PaymentStatus.REFUNDED);
            paymentRepository.save(payment);
            logAdminAction(getCurrentAdmin(), "PAYMENT_MANUAL_REFUND", "Payment", paymentId, "Manual refund processed successfully");
        } else {
            throw new RuntimeException("Refund failed via Khalti gateway");
        }
    }

    // =====================================================================
    // 5. REPORT & CONTENT MODERATION
    // =====================================================================

    @Override
    public List<AdminReportResponse> getPendingReports() {
        return reportRepository.findPendingReports()
                .stream().map(AdminReportResponse::from).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void resolveReport(Long reportId, String resolutionNote, String status) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new RuntimeException("Report not found"));

        report.setStatus(Report.ReportStatus.PENDING);
        report.setResolutionNote(resolutionNote);
        report.setResolvedAt(LocalDateTime.now());
        report.setResolvedBy(getCurrentAdmin());

        reportRepository.save(report);
        logAdminAction(getCurrentAdmin(), "REPORT_RESOLVED", "Report", reportId, "Report " + status + ": " + resolutionNote);
    }

    // =====================================================================
    // 6. AUDIT LOGGING
    // =====================================================================

    @Override
    public List<AdminAuditLogResponse> getAuditLogs() {
        return auditLogRepository.findAllOrderedByTimestampDesc()
                .stream()
                .map(AdminAuditLogResponse::from).collect(Collectors.toList());
    }

    /**
     * Logs every admin action for security and audit trail.
     */
    private void logAdminAction(User admin, String actionType, String targetEntity, Long targetId, String details) {
        AuditLog log = AuditLog.builder()
                .admin(admin)
                .actionType(actionType)
                .targetEntity(targetEntity)
                .targetId(targetId)
                .details(details)
                .timestamp(LocalDateTime.now()).build();
        auditLogRepository.save(log);
    }

    // =====================================================================
    // 7. ANALYTICS & DASHBOARD
    // =====================================================================

    @Override
    public AdminStatsResponse getDashboardStats() {
        log.info("AdminService: Starting getDashboardStats()");

        try {
            long totalUsers = userRepository.count();
            log.info("Total users: {}", totalUsers);

            long totalOwners = userRepository.countByRole(User.Role.OWNER);
            log.info("Total owners: {}", totalOwners);

            long totalClients = totalUsers - totalOwners;

            long pendingOwnerRequests = userRepository.countByRoleChangeRequestedTrueAndRequestedRole(User.Role.OWNER);
            log.info("Pending owner requests: {}", pendingOwnerRequests);

            long totalRooms = roomRepository.count();
            long approvedRooms = roomRepository.countByListingStatus(Room.ListingStatus.APPROVED);
            long pendingRooms = roomRepository.countByListingStatus(Room.ListingStatus.PENDING_PAYMENT);
            long reportedRooms = roomRepository.countByIsReportedTrue();

            BigDecimal normalListingRevenue = paymentRepository.getNormalListingRevenue();
            BigDecimal premiumListingRevenue = paymentRepository.getPremiumListingRevenue();
            BigDecimal locationUnlockRevenue = paymentRepository.getLocationUnlockRevenue();
            BigDecimal bookingPlatformRevenue = bookingService.getPlatformRevenue();
            BigDecimal totalRefundedAmount = paymentRepository.getTotalRefundedAmount();

            // Null-safe (default to ZERO if null)
            normalListingRevenue = normalListingRevenue != null ? normalListingRevenue : BigDecimal.ZERO;
            premiumListingRevenue = premiumListingRevenue != null ? premiumListingRevenue : BigDecimal.ZERO;
            locationUnlockRevenue = locationUnlockRevenue != null ? locationUnlockRevenue : BigDecimal.ZERO;
            bookingPlatformRevenue = bookingPlatformRevenue != null ? bookingPlatformRevenue : BigDecimal.ZERO;
            totalRefundedAmount = totalRefundedAmount != null ? totalRefundedAmount : BigDecimal.ZERO;

            long totalBookings = bookingService.countTotalBookings();
            long totalCancelledBookings = bookingRepository.countByStatus(Booking.BookingStatus.CANCELLED);

            log.info("Stats calculated successfully");

            return AdminStatsResponse.builder()
                    .totalUsers(totalUsers)
                    .totalClients(totalClients)
                    .totalOwners(totalOwners)
                    .pendingOwnerRequests(pendingOwnerRequests)
                    .totalRooms(totalRooms)
                    .approvedRooms(approvedRooms)
                    .pendingRooms(pendingRooms)
                    .reportedRooms(reportedRooms)
                    .normalListingRevenue(normalListingRevenue)
                    .premiumListingRevenue(premiumListingRevenue)
                    .locationUnlockRevenue(locationUnlockRevenue)
                    .bookingPlatformRevenue(bookingPlatformRevenue)
                    .totalBookings(totalBookings)
                    .totalCancelledBookings(totalCancelledBookings)
                    .totalRefundedAmount(totalRefundedAmount)
                    .build();
        } catch (Exception e) {
            log.error("Failed to compute dashboard stats", e);
            throw new RuntimeException("Error calculating dashboard stats: " + e.getMessage(), e);
        }
    }

    // =====================================================================
    // 8. PRIVATE HELPERS
    // =====================================================================

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
    }

    private Room getRoom(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Room not found with id: " + id));
    }


    private User getCurrentAdmin() {
        User user = authService.getCurrentAuthenticatedUser();
        if (user.getRole() != User.Role.ADMIN) {
            throw new SecurityException("Access denied: Admin role required");
        }
        return user;
    }
}