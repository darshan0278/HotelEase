package com.hotelease.repository;

import com.hotelease.entity.Hotel;
import com.hotelease.entity.Room;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface HotelRepository extends JpaRepository<Hotel, Long> {
    List<Hotel> findByCityIgnoreCaseAndIsActiveTrue(String city);
    Page<Hotel> findByCityIgnoreCaseAndIsActiveTrue(String city, Pageable pageable);
    List<Hotel> findByIsActiveTrue();
    Page<Hotel> findByIsActiveTrue(Pageable pageable);

    @Query("SELECT h FROM Hotel h WHERE h.isActive = true AND " +
           "(LOWER(h.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           " LOWER(h.city) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           " LOWER(h.description) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<Hotel> searchHotels(@Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT h FROM Hotel h WHERE h.isActive = true AND h.id IN " +
           "(SELECT DISTINCT r.hotel.id FROM Room r WHERE r.isActive = true AND r.type = :type)")
    List<Hotel> findHotelsWithRoomType(@Param("type") Room.RoomType type);
}