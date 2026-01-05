package com.sanam.roombookingsystem.dto.review;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ReviewResponse {

    private Long reviewId;
    private Long roomId;
    private String roomTitle;
    private String clientName;
    private Integer rating;
    private String comment;
    private boolean isApproved;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
