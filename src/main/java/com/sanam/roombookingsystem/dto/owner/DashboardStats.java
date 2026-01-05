package com.sanam.roombookingsystem.dto.owner;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStats {
    private int totalRooms;
    private int activeRooms;
    private int pendingRooms;
    private int approvedRooms;
    private int rejectedRooms;
    private int availableRooms;
    private int occupiedRooms;

    // Room status distribution
    private Map<String, Integer> roomStatusDistribution;

    // Monthly statistics
    private BigDecimal monthlyRevenue;
    private BigDecimal totalRevenue;
    private int monthlyBookings;
    private int totalBookings;

    // Performance metrics
    private double averageRoomRating;
    private int totalReviews;
    private int pendingVerifications;

    // Quick actions count
    private int roomsNeedingAttention;
    private int expiredListings;
}