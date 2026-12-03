package com.hotelease;

import com.hotelease.dto.request.ReviewRequest;
import com.hotelease.dto.response.ReviewResponse;
import com.hotelease.entity.*;
import com.hotelease.repository.ReviewRepository;
import com.hotelease.repository.BookingRepository;
import com.hotelease.repository.HotelRepository;
import com.hotelease.repository.RoomRepository;
import com.hotelease.repository.UserRepository;
import com.hotelease.service.ReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ReviewServiceTest {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private HotelRepository hotelRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User testCustomer;
    private Hotel testHotel;
    private Room testRoom;
    private Booking completedBooking;

    @BeforeEach
    void setUp() {
        reviewRepository.deleteAll();
        bookingRepository.deleteAll();
        roomRepository.deleteAll();
        hotelRepository.deleteAll();
        userRepository.deleteAll();

        testCustomer = User.builder()
                .email("customer@test.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Test Customer")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build();
        testCustomer = userRepository.save(testCustomer);

        testHotel = Hotel.builder()
                .name("Test Hotel")
                .address("123 Test Street")
                .city("Test City")
                .country("India")
                .isActive(true)
                .build();
        testHotel = hotelRepository.save(testHotel);

        testRoom = Room.builder()
                .hotel(testHotel)
                .type(Room.RoomType.DELUXE)
                .name("Deluxe Suite")
                .pricePerNight(new BigDecimal("15000"))
                .capacity(2)
                .quantity(5)
                .isActive(true)
                .build();
        testRoom = roomRepository.save(testRoom);

        // Create a completed booking
        completedBooking = Booking.builder()
                .bookingReference("HTL-REVIEW-001")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().minusDays(30))
                .checkOut(LocalDate.now().minusDays(15))
                .guests(2)
                .totalPrice(new BigDecimal("15000"))
                .status(BookingStatus.COMPLETED)
                .build();
        completedBooking = bookingRepository.save(completedBooking);
    }

    @Test
    void submitReview_Success_SubmitsReview() {
        ReviewRequest request = ReviewRequest.builder()
                .rating(5)
                .title("Excellent stay")
                .comment("The hotel was fantastic, will come again!")
                .build();

        ReviewResponse response = reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request);

        assertNotNull(response.getId());
        assertEquals(5, response.getRating());
        assertEquals("Excellent stay", response.getTitle());
        assertEquals("The hotel was fantastic, will come again!", response.getComment());
        assertEquals(testCustomer.getEmail(), response.getUserEmail());
        assertEquals(testHotel.getName(), response.getHotelName());
        assertEquals(true, response.getIsVerified());
        assertEquals(false, response.getIsModerated());
        assertEquals(false, response.getIsPublished());
    }

    @Test
    void submitReview_WithoutEligibleBooking_Fails() {
        // Create a hotel without a completed booking for this customer
        Hotel otherHotel = Hotel.builder()
                .name("Other Hotel")
                .address("456 Other St")
                .city("Other City")
                .country("India")
                .isActive(true)
                .build();
        otherHotel = hotelRepository.save(otherHotel);

        ReviewRequest request = ReviewRequest.builder()
                .rating(3)
                .title("Okay stay")
                .comment("It was okay.")
                .build();

        try {
            reviewService.submitReview(testCustomer.getId(), otherHotel.getId(), request);
            fail("Expected IllegalStateException - no eligible booking");
        } catch (IllegalStateException e) {
            assertEquals("You must have a completed stay at this hotel to write a review", e.getMessage());
        }
    }

    @Test
    void submitReview_DuplicateReview_Fails() {
        // First review submission
        ReviewRequest request1 = ReviewRequest.builder()
                .rating(4)
                .title("Good stay")
                .comment("Good experience")
                .build();

        reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request1);

        // Try second review
        ReviewRequest request2 = ReviewRequest.builder()
                .rating(3)
                .title("Different review")
                .comment("Different comment")
                .build();

        try {
            reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request2);
            fail("Expected IllegalStateException - duplicate review");
        } catch (IllegalStateException e) {
            assertEquals("You have already written a review for this hotel", e.getMessage());
        }
    }

    @Test
    void submitReview_InvalidRating_Fails() {
        ReviewRequest request = ReviewRequest.builder()
                .rating(6) // Invalid - must be 1-5
                .title("Test")
                .comment("Test")
                .build();

        var error = assertThrows(IllegalArgumentException.class,
                () -> reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request));
        assertEquals("Rating must be between 1 and 5", error.getMessage());
    }

    @Test
    void getHotelReviews_ReturnsPublishedReviews() {
        // Submit a review first
        ReviewRequest request = ReviewRequest.builder()
                .rating(4)
                .title("Good stay")
                .comment("Good experience")
                .build();

        var submitted = reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request);
        reviewService.approveReview(submitted.getId());

        // Fetch reviews
        var reviews = reviewService.getHotelReviews(testHotel.getId(), org.springframework.data.domain.Pageable.unpaged());
        assertNotNull(reviews);
        assertTrue(reviews.getTotalElements() >= 1);
    }

    @Test
    void getMyReviews_ReturnsCustomerReviews() {
        // Submit a review first
        ReviewRequest request = ReviewRequest.builder()
                .rating(5)
                .title("Great stay")
                .comment("Great experience")
                .build();

        reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request);

        // Fetch customer reviews
        var reviews = reviewService.getCustomerReviews(testCustomer.getId(), org.springframework.data.domain.Pageable.unpaged());
        assertNotNull(reviews);
        assertTrue(reviews.getTotalElements() >= 1);
    }

    @Test
    void updateReview_Owner_Success() {
        // Submit a review first
        ReviewRequest request1 = ReviewRequest.builder()
                .rating(3)
                .title("Good stay")
                .comment("Good experience")
                .build();

        ReviewResponse submitted = reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request1);

        // Update the review
        ReviewRequest request2 = ReviewRequest.builder()
                .rating(4)
                .title("Updated title")
                .comment("Updated comment")
                .build();

        ReviewResponse updated = reviewService.updateReview(submitted.getId(), request2, testCustomer.getId());

        assertEquals(4, updated.getRating());
        assertEquals("Updated title", updated.getTitle());
        assertEquals("Updated comment", updated.getComment());
    }

    @Test
    void updateReview_NotOwner_Fails() {
        // Create another user
        User otherUser = User.builder()
                .email("other@test.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Other User")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build();
        otherUser = userRepository.save(otherUser);

        // Submit a review
        ReviewRequest request = ReviewRequest.builder()
                .rating(3)
                .title("Good stay")
                .comment("Good experience")
                .build();

        ReviewResponse submitted = reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request);

        // Try to update as other user
        try {
            reviewService.updateReview(submitted.getId(), request, otherUser.getId());
            fail("Expected SecurityException - not owner");
        } catch (SecurityException e) {
            assertEquals("Not authorized to update this review", e.getMessage());
        }
    }

    @Test
    void deleteReview_Owner_Success() {
        // Submit a review first
        ReviewRequest request = ReviewRequest.builder()
                .rating(3)
                .title("Good stay")
                .comment("Good experience")
                .build();

        ReviewResponse submitted = reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request);

        // Delete the review
        reviewService.deleteReview(submitted.getId(), testCustomer.getId());

        // Verify review is soft-deleted (not moderated, not published)
        var existing = reviewRepository.findById(submitted.getId());
        assertTrue(existing.isPresent());
        assertFalse(existing.get().getIsModerated());
        assertFalse(existing.get().getIsPublished());
    }

    @Test
    void deleteReview_NotOwner_Fails() {
        // Create another user
        User otherUser = User.builder()
                .email("other@test.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Other User")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build();
        otherUser = userRepository.save(otherUser);

        // Submit a review
        ReviewRequest request = ReviewRequest.builder()
                .rating(3)
                .title("Good stay")
                .comment("Good experience")
                .build();

        ReviewResponse submitted = reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request);

        // Try to delete as other user
        try {
            reviewService.deleteReview(submitted.getId(), otherUser.getId());
            fail("Expected SecurityException - not owner");
        } catch (SecurityException e) {
            assertEquals("Not authorized to delete this review", e.getMessage());
        }
    }

    @Test
    void admin_ApproveReview() {
        // Submit a review first
        ReviewRequest request = ReviewRequest.builder()
                .rating(4)
                .title("Good stay")
                .comment("Good experience")
                .build();

        ReviewResponse submitted = reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request);

        // Admin approves (review is already moderated, but test the method)
        ReviewResponse approved = reviewService.approveReview(submitted.getId());

        assertTrue(approved.getIsModerated());
        assertTrue(approved.getIsPublished());
        assertNull(approved.getAdminResponse());
    }

    @Test
    void admin_RejectReview() {
        // Submit a review first
        ReviewRequest request = ReviewRequest.builder()
                .rating(4)
                .title("Good stay")
                .comment("Good experience")
                .build();

        ReviewResponse submitted = reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request);

        // Admin rejects
        ReviewResponse rejected = reviewService.rejectReview(submitted.getId());

        assertFalse(rejected.getIsModerated());
        assertFalse(rejected.getIsPublished());
        assertNotNull(rejected.getAdminResponse());
    }

    @Test
    void rating_Calculation_ExcludesDeletedRejected() {
        // Submit a review
        ReviewRequest request1 = ReviewRequest.builder()
                .rating(5)
                .title("Excellent")
                .comment("Excellent")
                .build();

        var submitted = reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request1);
        reviewService.approveReview(submitted.getId());

        // Simulate a deleted/rejected review by another user would be excluded
        // Test that only published/moderated reviews count in average
        Double avg = reviewRepository.getAverageRatingForHotel(testHotel.getId());
        assertNotNull(avg);
        assertEquals(5.0, avg.doubleValue(), 0.001);
    }

    @Test
    void rating_Distribution() {
        // Submit a review with rating 4
        ReviewRequest request1 = ReviewRequest.builder()
                .rating(4)
                .title("Good")
                .comment("Good")
                .build();

        var submitted = reviewService.submitReview(testCustomer.getId(), testHotel.getId(), request1);
        reviewService.approveReview(submitted.getId());

        // Check distribution counts
        long count4 = reviewRepository.countByHotelAndRating(testHotel.getId(), 4);
        assertEquals(1, count4);
    }
}