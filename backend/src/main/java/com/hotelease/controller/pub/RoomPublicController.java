package com.hotelease.controller.pub;

import com.hotelease.dto.response.RoomResponse;
import com.hotelease.entity.Room;
import com.hotelease.service.RoomService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/hotels/{hotelId}/rooms")
@RequiredArgsConstructor
@Slf4j
public class RoomPublicController {

    private final RoomService roomService;

    @GetMapping
    public ResponseEntity<Page<RoomResponse>> getRoomsByHotel(
            @PathVariable Long hotelId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) @jakarta.validation.constraints.Min(1) Integer guests,
            @PageableDefault(size = 20, sort = "type") Pageable pageable) {
        log.debug("Fetching rooms for hotel ID: {} with filters: type={}, minPrice={}, maxPrice={}",
                hotelId, type, minPrice, maxPrice);

        Room.RoomType roomType = null;
        if (type != null && !type.isBlank()) {
            try {
                roomType = Room.RoomType.valueOf(type.toUpperCase());
            } catch (IllegalArgumentException e) {
                // Invalid type - will be ignored
            }
        }

        Page<RoomResponse> rooms = roomService.filterRoomsByHotel(hotelId, roomType, minPrice, maxPrice, guests, pageable);
        return ResponseEntity.ok(rooms);
    }

    @GetMapping("/{roomId}")
    public ResponseEntity<RoomResponse> getRoomById(@PathVariable Long hotelId,
                                                     @PathVariable Long roomId) {
        log.debug("Fetching room ID: {} for hotel ID: {}", roomId, hotelId);
        RoomResponse room = roomService.getRoomById(roomId);
        if (!room.getHotelId().equals(hotelId)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(room);
    }
}
