package com.sanam.roombookingsystem.repository;

import com.sanam.roombookingsystem.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    Optional<Review> findByBookingId(Long bookingId);

    Optional<Review> findByIdAndUserId(Long reviewId, Long userId);

    List<Review> findByRoomIdAndIsDeletedFalseOrderByCreatedAtDesc(Long roomId);

    List<Review> findByUserIdAndIsDeletedFalse(Long userId);

    List<Review> findByRoomIdAndIsDeletedFalse(Long roomId);
}