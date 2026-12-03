package com.hotelease.repository;

import com.hotelease.entity.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findByHotelIdAndIsActiveTrue(Long hotelId);
    Page<Room> findByHotelIdAndIsActiveTrue(Long hotelId, Pageable pageable);
    List<Room> findByHotelIdAndTypeAndIsActiveTrue(Long hotelId, Room.RoomType type);

    @Query("SELECT r FROM Room r WHERE r.hotel.id = :hotelId AND r.isActive = true AND " +
           "r.capacity >= :guests AND r.quantity > (" +
           "   SELECT COUNT(b) FROM Booking b " +
           "   WHERE b.room.id = r.id AND b.status IN ('PENDING', 'CONFIRMED') " +
           "   AND b.checkIn < :checkOut AND b.checkOut > :checkIn" +
           ")")
    List<Room> findAvailableRooms(@Param("hotelId") Long hotelId,
                                   @Param("guests") Integer guests,
                                   @Param("checkIn") LocalDate checkIn,
                                   @Param("checkOut") LocalDate checkOut);

    // Filter rooms by hotel, type, and price range with pagination
    @Query("SELECT r FROM Room r WHERE r.hotel.id = :hotelId AND r.isActive = true " +
           "AND (:type IS NULL OR r.type = :type) " +
           "AND (:guests IS NULL OR r.capacity >= :guests) " +
           "AND (:minPrice IS NULL OR r.pricePerNight >= :minPrice) " +
           "AND (:maxPrice IS NULL OR r.pricePerNight <= :maxPrice)")
    Page<Room> filterRooms(@Param("hotelId") Long hotelId,
                           @Param("type") Room.RoomType type,
                           @Param("minPrice") BigDecimal minPrice,
                           @Param("maxPrice") BigDecimal maxPrice,
                           @Param("guests") Integer guests,
                           Pageable pageable);

    // Pessimistic lock for concurrent booking prevention
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Room r WHERE r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);
}