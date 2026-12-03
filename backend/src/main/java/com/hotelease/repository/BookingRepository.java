package com.hotelease.repository;

import com.hotelease.entity.Booking;
import com.hotelease.entity.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select booking from Booking booking where booking.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    Optional<Booking> findByBookingReference(String reference);
    List<Booking> findByUserId(Long userId);
    Page<Booking> findByUserId(Long userId, Pageable pageable);
    List<Booking> findByRoomId(Long roomId);
    List<Booking> findByStatus(BookingStatus status);
    Page<Booking> findByStatus(BookingStatus status, Pageable pageable);
    long countByStatus(BookingStatus status);
    boolean existsByUserIdAndRoomHotelIdAndStatus(Long userId, Long hotelId, BookingStatus status);
    List<Booking> findByUserIdAndRoomHotelIdAndStatus(Long userId, Long hotelId, BookingStatus status);

    @Query("SELECT b FROM Booking b WHERE b.room.id = :roomId AND " +
           "b.status IN ('PENDING', 'CONFIRMED') AND " +
           "b.checkIn < :checkOut AND b.checkOut > :checkIn")
    List<Booking> findConflictingBookings(@Param("roomId") Long roomId,
                                           @Param("checkIn") LocalDate checkIn,
                                           @Param("checkOut") LocalDate checkOut);

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.room.hotel.id = :hotelId AND " +
           "b.status IN ('CONFIRMED', 'COMPLETED') AND " +
           "b.checkIn >= :startDate AND b.checkOut <= :endDate")
    long countBookingsInPeriod(@Param("hotelId") Long hotelId,
                                @Param("startDate") LocalDate startDate,
                                @Param("endDate") LocalDate endDate);

    // Find PENDING bookings created before a specific time (for cleanup job)
    @Query("SELECT b FROM Booking b WHERE b.status = 'PENDING' AND b.createdAt < :cutoff")
    List<Booking> findByStatusAndCreatedAtBefore(@Param("cutoff") LocalDateTime cutoff);
}