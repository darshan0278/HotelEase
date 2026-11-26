package com.hotelease.dto.response;

import com.hotelease.entity.Review;
import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewResponse {
    private Long id;
    private String userEmail;
    private String userFullName;
    private String hotelName;
    private Long roomId;
    private String roomType;
    private Integer rating;
    private String title;
    private String comment;
    private Boolean isVerified;
    private Boolean isPublished;
    Boolean isModerated;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String adminResponse;
    private LocalDateTime respondedAt;

    public static ReviewResponse fromEntity(Review review) {
        return ReviewResponse.builder()
                .id(review.getId())
                .userEmail(review.getUser().getEmail())
                .userFullName(review.getUser().getFullName())
                .hotelName(review.getHotel().getName())
                .roomId(review.getRoom() != null ? review.getRoom().getId() : null)
                .roomType(review.getRoom() != null ? review.getRoom().getType().name() : null)
                .rating(review.getRating())
                .title(review.getTitle())
                .comment(review.getComment())
                .isVerified(review.getIsVerified())
                .isPublished(review.getIsPublished())
                .isModerated(review.getIsModerated())
                .createdAt(review.getCreatedAt())
                .updatedAt(review.getUpdatedAt())
                .adminResponse(review.getAdminResponse())
                .respondedAt(review.getRespondedAt())
                .build();
    }
}