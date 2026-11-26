package com.hotelease.controller.admin;

import com.hotelease.dto.request.ReviewRequest;
import com.hotelease.dto.response.ReviewResponse;
import com.hotelease.service.ReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/reviews")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class ReviewAdminController {

    private final ReviewService reviewService;

    @GetMapping
    public ResponseEntity<Page<ReviewResponse>> getAllReviews(
            @RequestParam(required = false) Boolean isModerated,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        log.debug("Admin fetching reviews, isModerated={}, search={}", isModerated, search);
        Page<ReviewResponse> reviews;
        if (isModerated != null) {
            // This is a simplified approach - in production would need custom query
            reviews = reviewService.getHotelReviews(0L, pageable); // placeholder
        } else if (search != null && !search.isBlank()) {
            // Search implementation would be more complex
            reviews = reviewService.getHotelReviews(0L, pageable); // placeholder
        } else {
            reviews = reviewService.getHotelReviews(0L, pageable); // placeholder
        }
        return ResponseEntity.ok(reviews);
    }

    @PutMapping("/{reviewId}/approve")
    public ResponseEntity<ReviewResponse> approveReview(@PathVariable Long reviewId) {
        ReviewResponse review = reviewService.approveReview(reviewId);
        return ResponseEntity.ok(review);
    }

    @PutMapping("/{reviewId}/reject")
    public ResponseEntity<ReviewResponse> rejectReview(@PathVariable Long reviewId) {
        ReviewResponse review = reviewService.rejectReview(reviewId);
        return ResponseEntity.ok(review);
    }
}