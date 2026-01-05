package com.sanam.roombookingsystem.repository;

import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AdminRepository extends JpaRepository<User, Long> {

    // === USERS ===
    @Query("SELECT u FROM User u WHERE u.role = 'OWNER' AND u.roleChangeRequested = true")
    List<User> findPendingOwnerRequests();

    @Query("SELECT u FROM User u WHERE u.isActive = false")
    List<User> findDeactivatedUsers();

    @Query("SELECT COUNT(u) FROM User u WHERE u.role = 'USER'")
    long countClients();

    @Query("SELECT COUNT(u) FROM User u WHERE u.role = 'OWNER'")
    long countOwners();

    // === ROOMS ===
    @Query("SELECT r FROM Room r WHERE r.listingStatus = 'PENDING'")
    java.util.List<Room> findPendingRooms();

    @Query("SELECT r FROM Room r WHERE r.listingStatus = 'FLAGGED' OR r.isReported = true")
    List<Room> findByIsReportedTrue();

    @Query("SELECT COUNT(r) FROM Room r WHERE r.listingStatus = 'APPROVED'")
    long countApprovedRooms();

    @Query("SELECT COUNT(r) FROM Room r")
    long countTotalRooms();
}
