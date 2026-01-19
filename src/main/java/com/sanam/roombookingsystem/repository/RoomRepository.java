package com.sanam.roombookingsystem.repository;

import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoomRepository
        extends JpaRepository<Room, Long>, JpaSpecificationExecutor<Room> {

    List<Room> findAllByOwnerId(Long ownerId);
    List<Room> findByOwnerEmailAndListingStatus(String ownerEmail, Room.ListingStatus listingStatus);

    @Query("""
            SELECT r
            FROM Room r
            WHERE r.owner.email = :ownerEmail
              AND (r.listingStatus = 'PENDING'
               OR r.listingStatus = 'FLAGGED'
               OR r.flagCount > 0
               OR r.isReported = true
               OR r.adminVerified = false
               OR (r.roomRating IS NOT NULL AND r.roomRating < 2.0))
            """)
    List<Room> findRoomsNeedingAttention(@Param("ownerEmail") String ownerEmail);

    @Query("""
            SELECT r
            FROM Room r
            WHERE r.owner.email = :ownerEmail
              AND r.isAvailable = true
              AND r.listingStatus = 'APPROVED'
            """)
    List<Room> findAvailableRoomsByOwner(@Param("ownerEmail") String ownerEmail);

    @Query("""
            SELECT r
            FROM Room r
            WHERE r.owner.email = :ownerEmail
              AND r.isAvailable = false
              AND r.listingStatus = 'APPROVED'
            """)
    List<Room> findOccupiedRoomsByOwner(@Param("ownerEmail") String ownerEmail);

    long countByOwnerId(Long ownerId);
    long countByOwnerIdAndListingStatus(Long ownerId, Room.ListingStatus listingStatus);

    @Query("""
            SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END
            FROM Room r
            WHERE r.id = :roomId
              AND r.owner.email = :ownerEmail
            """)
    boolean existsByIdAndOwnerEmail(@Param("roomId") Long roomId,
                                    @Param("ownerEmail") String ownerEmail);

    List<Room> findAllByOwnerEmail(String ownerEmail);
    List<Room> findAllByListingStatus(Room.ListingStatus listingStatus);
    List<Room> findByIsReportedTrue();

    // === ADMIN SEARCH ===
    @Query("SELECT r FROM Room r WHERE " +
            "LOWER(r.title) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
            "LOWER(r.city) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
            "LOWER(r.owner.email) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<Room> searchRooms(@Param("q") String q);

    List<Room> findByOwner(User owner);

    long countByListingStatus(Room.ListingStatus status);
    long countByIsReportedTrue();
}