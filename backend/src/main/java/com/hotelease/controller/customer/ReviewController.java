package com.hotelease.controller.customer;

import com.hotelease.dto.request.ReviewRequest;
import com.hotelease.dto.response.ReviewResponse;
import com.hotelease.service.ReviewService;
import com.hotelease.repository.ReviewRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/hotels/{hotelId}/reviews")
@RequiredArgsConstructor
@Slf4j
public class ReviewController {

    private final ReviewService reviewService;
    private final ReviewRepository reviewRepository;

    @GetMapping("/rating")
    public Rating rating(@PathVariable Long hotelId) {
        return new Rating(reviewRepository.getAverageRatingForHotel(hotelId));
    }

    public record Rating(Double average) {}

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ReviewResponse> submitReview(
            @PathVariable Long hotelId,
            @Valid @RequestBody ReviewRequest request,
            Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        log.info("User {} submitting review for hotel {}", userId, hotelId);
        ReviewResponse review = reviewService.submitReview(userId, hotelId, request);
        return ResponseEntity.status(201).body(review);
    }

    @GetMapping
    public ResponseEntity<Page<ReviewResponse>> getHotelReviews(
            @PathVariable Long hotelId,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        log.debug("Fetching reviews for hotel {}", hotelId);
        Page<ReviewResponse> reviews = reviewService.getHotelReviews(hotelId, pageable);
        return ResponseEntity.ok(reviews);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Page<ReviewResponse>> getMyReviews(
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable,
            Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        log.debug("Fetching reviews for user {}", userId);
        Page<ReviewResponse> reviews = reviewService.getCustomerReviews(userId, pageable);
        return ResponseEntity.ok(reviews);
    }

    @PutMapping("/{reviewId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ReviewResponse> updateReview(
            @PathVariable Long hotelId,
            @PathVariable Long reviewId,
            @Valid @RequestBody ReviewRequest request,
            Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        log.info("User {} updating review {}", userId, reviewId);
        ReviewResponse review = reviewService.updateReview(reviewId, request, userId);
        return ResponseEntity.ok(review);
    }

    @DeleteMapping("/{reviewId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Void> deleteReview(
            @PathVariable Long hotelId,
            @PathVariable Long reviewId,
            Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        log.info("User {} deleting review {}", userId, reviewId);
        reviewService.deleteReview(reviewId, userId);
        return ResponseEntity.noContent().build();
    }

    private Long getCurrentUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new SecurityException("Not authenticated");
        }
        return ((com.hotelease.entity.User) authentication.getPrincipal()).getId();
    }
}