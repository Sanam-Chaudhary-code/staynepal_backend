package com.sanam.roombookingsystem.dto.admin;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class AdminStatsResponse {
    private long totalUsers;
    private long totalClients;
    private long totalOwners;
    private long pendingOwnerRequests;
    private long totalRooms;
    private long approvedRooms;
    private long pendingRooms;
    private long reportedRooms;

    // Revenue & Booking Stats
    private BigDecimal normalListingRevenue;      // 300
    private BigDecimal premiumListingRevenue;     // 1000
    private BigDecimal locationUnlockRevenue;     // 100
    private BigDecimal bookingPlatformRevenue;    // 10% fee from bookings
    private long totalBookings;
    private long totalCancelledBookings;
    private BigDecimal totalRefundedAmount;
}
