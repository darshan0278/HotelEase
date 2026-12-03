package com.hotelease.repository;

import com.hotelease.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByHotelIdAndIsPublishedTrueAndIsModeratedTrue(Long hotelId);
    Page<Review> findByHotelIdAndIsPublishedTrueAndIsModeratedTrue(Long hotelId, Pageable pageable);
    Page<Review> findByUserId(Long userId, Pageable pageable);
    List<Review> findByUserIdAndIsPublishedTrueAndIsModeratedTrue(Long userId);
    Page<Review> findByUserIdAndIsPublishedTrueAndIsModeratedTrue(Long userId, Pageable pageable);
    Optional<Review> findByBookingId(Long bookingId);
    boolean existsByBookingId(Long bookingId);
    boolean existsByHotelIdAndUserId(Long hotelId, Long userId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.hotel.id = :hotelId AND r.isPublished = true AND r.isModerated = true")
    Double getAverageRatingForHotel(@Param("hotelId") Long hotelId);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.hotel.id = :hotelId AND r.isPublished = true AND r.isModerated = true AND r.rating = :rating")
    long countByHotelAndRating(@Param("hotelId") Long hotelId, @Param("rating") Integer rating);

    @Query("SELECT r FROM Review r WHERE r.booking.user.id = :userId AND r.isPublished = true AND r.isModerated = true")
    List<Review> findByUserId(Long userId);

    @Query("SELECT r FROM Review r WHERE r.booking.user.id = :userId")
    List<Review> findAllByUserId(Long userId);
}