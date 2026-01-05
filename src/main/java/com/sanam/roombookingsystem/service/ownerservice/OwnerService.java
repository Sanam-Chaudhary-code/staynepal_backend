package com.sanam.roombookingsystem.service.ownerservice;

import com.sanam.roombookingsystem.dto.owner.DashboardStats;
import com.sanam.roombookingsystem.dto.owner.OwnerRoomResponse;
import com.sanam.roombookingsystem.dto.owner.RoomStatusCount;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.entity.User;

import java.util.List;

public interface OwnerService {

    // Dashboard stats for owner
    DashboardStats getOwnerStats(String ownerEmail);

    // All rooms of owner
    List<OwnerRoomResponse> getOwnerRooms(String ownerEmail);

    // Count rooms by listing status
    List<RoomStatusCount> getRoomStatusCounts(String ownerEmail);

    List<OwnerRoomResponse> getAvailableRooms(String ownerEmail);

    List<OwnerRoomResponse> getOccupiedRooms(String ownerEmail);

    // Filter rooms by status
    List<OwnerRoomResponse> getRoomsByStatus(String ownerEmail, Room.ListingStatus status);

    // Rooms needing attention (pending, flagged, low rating, unverified, etc.)
    List<OwnerRoomResponse> getRoomsNeedingAttention(String ownerEmail);

    boolean isRoomOwner(Long roomId, String ownerEmail);
}
