package com.sanam.roombookingsystem.controller.review;

import com.sanam.roombookingsystem.dto.review.ReviewRequest;
import com.sanam.roombookingsystem.dto.review.ReviewResponse;
import com.sanam.roombookingsystem.entity.User;
import com.sanam.roombookingsystem.service.reviewservice.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    // POST: Submit a review (after checkout)
    @PostMapping
    public ResponseEntity<ReviewResponse> createReview(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ReviewRequest request) {

        ReviewResponse response = reviewService.createReview(user.getId(), request);
        return ResponseEntity.ok(response);
    }

    // PATCH: Update my review
    @PatchMapping("/{reviewId}")
    public ResponseEntity<ReviewResponse> updateReview(
            @AuthenticationPrincipal User user,
            @PathVariable Long reviewId,
            @Valid @RequestBody ReviewRequest request
    ) {

        ReviewResponse response = reviewService.updateReview(user.getId(), reviewId, request);
        return ResponseEntity.ok(response);
    }

    // DELETE: Delete my review
    @DeleteMapping("/{reviewId}")
    public ResponseEntity<String> deleteReview(
            @AuthenticationPrincipal User user,
            @PathVariable Long reviewId
    ) {

        reviewService.deleteReview(user.getId(), reviewId);
        return ResponseEntity.ok("Review deleted");
    }

    // GET: My reviews
    @GetMapping("/my-reviews")
    public ResponseEntity<List<ReviewResponse>> getMyReviews(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(reviewService.getMyReviews(user.getId()));
    }

    // GET: Reviews for a room (public)
    @GetMapping("/room/{roomId}")
    public ResponseEntity<List<ReviewResponse>> getRoomReviews(@PathVariable Long roomId) {
        return ResponseEntity.ok(reviewService.getReviewsByRoom(roomId));
    }
}
