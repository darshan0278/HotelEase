package com.hotelease.service;

import com.hotelease.dto.request.ReviewRequest;
import com.hotelease.dto.response.ReviewResponse;
import com.hotelease.entity.*;
import com.hotelease.exception.ResourceNotFoundException;
import com.hotelease.repository.ReviewRepository;
import com.hotelease.repository.BookingRepository;
import com.hotelease.repository.HotelRepository;
import com.hotelease.repository.RoomRepository;
import com.hotelease.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;

    @Transactional
    public ReviewResponse submitReview(Long userId, Long hotelId, ReviewRequest request) {
        if (request.getRating() == null || request.getRating() < 1 || request.getRating() > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5");
        }
        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", "id", hotelId));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        boolean hasEligibleBooking = bookingRepository.existsByUserIdAndRoomHotelIdAndStatus(
                userId, hotelId, BookingStatus.COMPLETED);

        if (!hasEligibleBooking) {
            throw new IllegalStateException("You must have a completed stay at this hotel to write a review");
        }

        if (reviewRepository.existsByHotelIdAndUserId(hotelId, userId)) {
            throw new IllegalStateException("You have already written a review for this hotel");
        }

        Booking eligibleBooking = bookingRepository.findByUserIdAndRoomHotelIdAndStatus(
                userId, hotelId, BookingStatus.COMPLETED)
                .stream()
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Eligible booking", "user-hotel", "not found"));

        Review review = Review.builder()
                .user(user)
                .hotel(hotel)
                .room(eligibleBooking.getRoom())
                .booking(eligibleBooking)
                .rating(request.getRating())
                .title(request.getTitle())
                .comment(request.getComment())
                .isVerified(true)
                .isModerated(false)
                .isPublished(false)
                .build();

        review = reviewRepository.save(review);
        log.info("Review {} submitted by user {} for hotel {}", review.getId(), userId, hotelId);
        return ReviewResponse.fromEntity(review);
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getHotelReviews(Long hotelId, Pageable pageable) {
        return reviewRepository.findByHotelIdAndIsPublishedTrueAndIsModeratedTrue(hotelId, pageable)
                .map(review -> {
                    ReviewResponse response = ReviewResponse.fromEntity(review);
                    response.setUserEmail(null);
                    return response;
                });
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getCustomerReviews(Long userId, Pageable pageable) {
        return reviewRepository.findByUserId(userId, pageable)
                .map(ReviewResponse::fromEntity);
    }

    @Transactional
    public ReviewResponse updateReview(Long reviewId, ReviewRequest request, Long userId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", "id", reviewId));

        // Verify ownership - user must be the review author
        if (!review.getUser().getId().equals(userId)) {
            throw new SecurityException("Not authorized to update this review");
        }

        review.setRating(request.getRating());
        review.setTitle(request.getTitle());
        review.setComment(request.getComment());
        review.setUpdatedAt(LocalDateTime.now());

        review = reviewRepository.save(review);
        return ReviewResponse.fromEntity(review);
    }

    @Transactional
    public void deleteReview(Long reviewId, Long userId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", "id", reviewId));

        // Verify ownership
        if (!review.getUser().getId().equals(userId)) {
            throw new SecurityException("Not authorized to delete this review");
        }

        // Soft delete - mark as not moderated/admin-deleted
        review.setIsModerated(false);
        review.setIsPublished(false);
        review.setAdminResponse("Review removed by user");
        review.setRespondedAt(LocalDateTime.now());
        reviewRepository.save(review);
    }

    @Transactional(readOnly = true)
    public boolean hasEligibleBooking(Long userId, Long hotelId) {
        return bookingRepository.existsByUserIdAndRoomHotelIdAndStatus(
                userId, hotelId, BookingStatus.COMPLETED);
    }

    // Admin methods
    @Transactional
    public ReviewResponse approveReview(Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", "id", reviewId));

        if (!review.getIsModerated()) {
            review.setIsModerated(true);
            review.setIsPublished(true);
            review.setAdminResponse(null);
            review.setRespondedAt(LocalDateTime.now());
        }
        review = reviewRepository.save(review);
        return ReviewResponse.fromEntity(review);
    }

    @Transactional
    public ReviewResponse rejectReview(Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review", "id", reviewId));

        if (review.getIsModerated() || review.getAdminResponse() == null) {
            review.setIsModerated(false);
            review.setIsPublished(false);
            review.setAdminResponse("Review rejected by admin");
            review.setRespondedAt(LocalDateTime.now());
        }
        review = reviewRepository.save(review);
        return ReviewResponse.fromEntity(review);
    }
}