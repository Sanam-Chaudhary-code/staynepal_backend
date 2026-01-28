package com.sanam.roombookingsystem.service.adminservice;

import com.sanam.roombookingsystem.dto.admin.*;
import com.sanam.roombookingsystem.dto.booking.BookingResponse;
import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * AdminService - Central interface for all admin panel operations.
 * Provides comprehensive management capabilities for users, rooms, bookings,
 * payments, reports, moderation, and audit logging.
 */
public interface AdminService {

    // =====================================================================
    // 1. USER MANAGEMENT
    // =====================================================================
    // Basic user listing and role change requests

    /**
     * Retrieves all registered users in the system (for admin overview).
     */
    List<AdminPendingOwnerResponse> getAllUsers();

    /**
     * Retrieves users who have requested to become owners (pending approval).
     */
    List<AdminPendingOwnerResponse> getPendingOwnerRequests();

    /**
     * Approves a user's request to become an owner.
     */
    void approveOwnerRequest(Long userId);

    /**
     * Rejects a user's request to become an owner.
     */
    void rejectOwnerRequest(Long userId);

    /**
     * Bans a user (deactivates account).
     */
    void banUser(Long userId);

    /**
     * Unbans a previously banned user (reactivates account).
     */
    void unbanUser(Long userId);

    /**
     * Searches users by name, email, or phone (partial match).
     */
    List<AdminUserDetailsResponse> searchUsers(String q);

    /**
     * Retrieves detailed profile of a specific user including their bookings,
     * owned rooms, and payment history.
     */
    AdminUserDetailsResponse getUserDetails(Long userId);

    /**
     * Admin-forced password reset for a user (security/support use case).
     */
    void adminResetPassword(Long userId, String newPassword);


    // =====================================================================
    // 2. ROOM MANAGEMENT & MODERATION
    // =====================================================================

    /**
     * Retrieves all rooms awaiting admin approval.
     */
    List<AdminRoomResponse> getPendingRooms();

    /**
     * Retrieves all rooms reported by users for review.
     */
    List<AdminRoomResponse> getReportedRooms();

    /**
     * Approves a pending room listing.
     */
    void approveRoom(Long roomId);

    /**
     * Rejects a room listing (with reason logged elsewhere if needed).
     */
    void rejectRoom(Long roomId, String reason);

    /**
     * Permanently deletes a room (soft or hard delete based on implementation).
     */
    void deleteRoom(Long roomId);

    /**
     * Searches rooms by title, city, or owner email.
     */
    List<AdminRoomResponse> searchRooms(String q);

    /**
     * Temporarily blocks a room (e.g., due to violation).
     */
    void blockRoom(Long roomId, String reason);

    /**
     * Unblocks a previously blocked room.
     */
    void unblockRoom(Long roomId);


    // =====================================================================
    // 3. BOOKING MANAGEMENT
    // =====================================================================

    Page<Booking> getAllBookings(Pageable pageable);

    /**
     * Searches and filters bookings by date range, status, client, owner, or room.
     */
    List<BookingResponse> searchBookings(
            LocalDate fromDate,
            LocalDate toDate,
            Booking.BookingStatus status,
            Long userId,
            Long roomId);

    /**
     * Retrieves full timeline of a booking including payments and audit actions.
     */
    AdminBookingDetailsResponse getBookingTimeline(Long bookingId);

    /**
     * Force-cancels a booking (admin override, e.g., fraud or dispute).
     */
    void forceCancelBooking(Long bookingId);


    // =====================================================================
    // 4. PAYMENT & REVENUE MANAGEMENT
    // =====================================================================

    /**
     * Retrieves all payments with optional filters (status, date, type).
     */
    List<AdminPaymentResponse> getAllPayments(Payment.PaymentStatus status, LocalDateTime fromDate, LocalDateTime toDate, Payment.PaymentType type);

    /**
     * Initiates a manual refund via payment gateway (support/refund cases).
     */
    void manualRefund(Long paymentId);


    // =====================================================================
    // 5. REPORT & CONTENT MODERATION
    // =====================================================================

    /**
     * Retrieves all pending reports (rooms or users flagged by community).
     */
    List<AdminReportResponse> getPendingReports();

    /**
     * Resolves or dismisses a report with admin note.
     */
    void resolveReport(Long reportId, String resolutionNote, String status); // "RESOLVED" or "DISMISSED"


    // =====================================================================
    // 6. AUDIT & SECURITY
    // =====================================================================

    /**
     * Retrieves full audit log of all admin actions (who did what and when).
     */
    List<AdminAuditLogResponse> getAuditLogs();


    // =====================================================================
    // 7. ANALYTICS & DASHBOARD
    // =====================================================================

    /**
     * Returns comprehensive statistics for the admin dashboard
     * (users, rooms, revenue, bookings, etc.).
     */
    AdminStatsResponse getDashboardStats();
}