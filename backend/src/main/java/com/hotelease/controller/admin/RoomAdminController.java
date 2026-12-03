package com.hotelease.controller.admin;

import com.hotelease.dto.request.RoomRequest;
import com.hotelease.dto.response.RoomResponse;
import com.hotelease.entity.Room;
import com.hotelease.service.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/admin/rooms")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class RoomAdminController {

    private final RoomService roomService;

    @PostMapping("/{hotelId}")
    public ResponseEntity<RoomResponse> createRoom(@PathVariable Long hotelId,
                                                   @Valid @RequestBody RoomRequest request) {
        log.info("Admin creating room for hotel ID: {}", hotelId);
        RoomResponse response = roomService.createRoom(hotelId, request);
        return ResponseEntity.status(201).body(response);
    }

    @PutMapping("/{roomId}")
    public ResponseEntity<RoomResponse> updateRoom(@PathVariable Long roomId,
                                                   @Valid @RequestBody RoomRequest request) {
        log.info("Admin updating room ID: {}", roomId);
        RoomResponse response = roomService.updateRoom(roomId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{roomId}")
    public ResponseEntity<Void> deactivateRoom(@PathVariable Long roomId) {
        log.info("Admin deactivating room ID: {}", roomId);
        roomService.deactivateRoom(roomId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{hotelId}")
    public ResponseEntity<Page<RoomResponse>> listRooms(
            @PathVariable Long hotelId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) @jakarta.validation.constraints.Min(1) Integer guests,
            @PageableDefault(size = 20) Pageable pageable) {
        Room.RoomType roomType = null;
        if (type != null && !type.isBlank()) {
            try {
                roomType = Room.RoomType.valueOf(type.toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }
        return ResponseEntity.ok(roomService.filterRoomsByHotel(hotelId, roomType, minPrice, maxPrice, guests, pageable));
    }
}