package com.sanam.roombookingsystem.service.reviewservice;

import com.sanam.roombookingsystem.dto.review.ReviewRequest;
import com.sanam.roombookingsystem.dto.review.ReviewResponse;
import com.sanam.roombookingsystem.entity.Booking;
import com.sanam.roombookingsystem.entity.Review;
import com.sanam.roombookingsystem.entity.Room;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.repository.BookingRepository;
import com.sanam.roombookingsystem.repository.ReviewRepository;
import com.sanam.roombookingsystem.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;

    @Override
    public ReviewResponse createReview(Long userId, ReviewRequest request) {
        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (!booking.getClientId().getId().equals(userId)) {
            throw new RuntimeException("You are not authorized to review this booking");
        }

        if (booking.getStatus() != Booking.BookingStatus.CHECKED_OUT) {
            throw new RuntimeException("You can only review after checkout");
        }

        if (booking.getRoomId().getOwner().getId().equals(userId)) {
            throw new RuntimeException("You cannot review your own room");
        }

        if (reviewRepository.findByBookingId(booking.getId()).isPresent()) {
            throw new RuntimeException("You have already reviewed this booking");
        }

        Review review = Review.builder()
                .booking(booking)
                .user(booking.getClientId())
                .room(booking.getRoomId())
                .rating(request.getRating())
                .comment(request.getComment())
                .isDeleted(false)
                .build();

        Review savedReview = reviewRepository.save(review);

        updateRoomRating(booking.getRoomId());

        return mapToResponse(savedReview);
    }

    @Override
    public ReviewResponse updateReview(Long userId, Long reviewId, ReviewRequest request) {
        Review review = reviewRepository.findByIdAndUserId(reviewId, userId)
                .orElseThrow(() -> new RuntimeException("Review not found or not yours"));

        if (review.getIsDeleted()) {
            throw new RuntimeException("Cannot update deleted review");
        }

        review.setRating(request.getRating());
        review.setComment(request.getComment());

        Review updated = reviewRepository.save(review);

        updateRoomRating(review.getRoom());

        return mapToResponse(updated);
    }

    @Override
    public void deleteReview(Long userId, Long reviewId) {
        Review review = reviewRepository.findByIdAndUserId(reviewId, userId)
                .orElseThrow(() -> new RuntimeException("Review not found or not yours"));

        review.setIsDeleted(true);
        reviewRepository.save(review);

        updateRoomRating(review.getRoom());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReviewResponse> getReviewsByRoom(Long roomId) {
        return reviewRepository.findByRoomIdAndIsDeletedFalseOrderByCreatedAtDesc(roomId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReviewResponse> getMyReviews(Long userId) {
        return reviewRepository.findByUserIdAndIsDeletedFalse(userId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public void rejectReview(Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new RuntimeException("Review not found"));

        review.setIsDeleted(true);
        reviewRepository.save(review);

        updateRoomRating(review.getRoom());
    }

    private void updateRoomRating(Room room) {
        List<Review> visibleReviews = reviewRepository.findByRoomIdAndIsDeletedFalse(room.getId());

        long count = visibleReviews.size();

        if (count == 0) {
            room.setRoomRating(null);
            room.setTotalReviews(0L);
        } else {
            double avg = visibleReviews.stream()
                    .mapToInt(Review::getRating)
                    .average()
                    .orElse(0.0);

            room.setRoomRating(BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));
            room.setTotalReviews(count);
        }

        roomRepository.save(room);
    }

    private ReviewResponse mapToResponse(Review review) {
        return ReviewResponse.builder()
                .reviewId(review.getId())
                .roomId(review.getRoom().getId())
                .roomTitle(review.getRoom().getTitle())
                .clientName(review.getUser().getFullName())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .updatedAt(review.getUpdatedAt())
                .build();
    }
}