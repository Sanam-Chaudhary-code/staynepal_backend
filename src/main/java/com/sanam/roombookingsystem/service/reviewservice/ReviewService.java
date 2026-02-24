package com.sanam.roombookingsystem.service.reviewservice;

import com.sanam.roombookingsystem.dto.review.ReviewRequest;
import com.sanam.roombookingsystem.dto.review.ReviewResponse;

import java.util.List;

public interface ReviewService {
    ReviewResponse createReview(Long userId, ReviewRequest request);

    ReviewResponse updateReview(Long userId, Long reviewId, ReviewRequest request);

    void deleteReview(Long userId, Long reviewId);

    List<ReviewResponse> getReviewsByRoom(Long roomId);

    List<ReviewResponse> getMyReviews(Long userId);

    void rejectReview(Long reviewId);
}