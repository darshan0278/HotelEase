package com.hotelease.service;

import com.hotelease.dto.request.RoomRequest;
import com.hotelease.dto.response.RoomResponse;
import com.hotelease.entity.Room;
import com.hotelease.entity.Hotel;
import com.hotelease.exception.ResourceNotFoundException;
import com.hotelease.repository.RoomRepository;
import com.hotelease.repository.HotelRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class RoomService {

    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;

    public RoomResponse createRoom(Long hotelId, RoomRequest request) {
        log.info("Creating room for hotel ID: {}", hotelId);

        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", "id", hotelId));

        // Validate room type
        Room.RoomType roomType;
        try {
            roomType = Room.RoomType.valueOf(request.getType().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid room type: " + request.getType() +
                    ". Valid types: SINGLE, DOUBLE, TWIN, SUITE, DELUXE, FAMILY");
        }

        Room room = Room.builder()
                .hotel(hotel)
                .type(roomType)
                .name(request.getName())
                .description(request.getDescription())
                .pricePerNight(request.getPricePerNight())
                .capacity(request.getCapacity())
                .quantity(request.getQuantity())
                .amenities(request.getAmenities())
                .sizeSqm(request.getSizeSqm() != null ? new BigDecimal(request.getSizeSqm()) : null)
                .bedType(request.getBedType())
                .viewType(request.getViewType())
                .isActive(true)
                .build();

        room = roomRepository.save(room);
        log.info("Room created with ID: {}", room.getId());
        return RoomResponse.fromEntity(room);
    }

    public RoomResponse updateRoom(Long roomId, RoomRequest request) {
        log.info("Updating room ID: {}", roomId);

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room", "id", roomId));

        // Validate room type if provided
        if (request.getType() != null && !request.getType().isBlank()) {
            try {
                Room.RoomType roomType = Room.RoomType.valueOf(request.getType().toUpperCase());
                room.setType(roomType);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid room type: " + request.getType() +
                        ". Valid types: SINGLE, DOUBLE, TWIN, SUITE, DELUXE, FAMILY");
            }
        }

        if (request.getName() != null) {
            room.setName(request.getName());
        }
        if (request.getDescription() != null) {
            room.setDescription(request.getDescription());
        }
        if (request.getPricePerNight() != null) {
            room.setPricePerNight(request.getPricePerNight());
        }
        if (request.getCapacity() != null) {
            room.setCapacity(request.getCapacity());
        }
        if (request.getQuantity() != null) {
            room.setQuantity(request.getQuantity());
        }
        if (request.getAmenities() != null) {
            room.setAmenities(request.getAmenities());
        }
        if (request.getSizeSqm() != null) {
            room.setSizeSqm(new BigDecimal(request.getSizeSqm()));
        }
        if (request.getBedType() != null) {
            room.setBedType(request.getBedType());
        }
        if (request.getViewType() != null) {
            room.setViewType(request.getViewType());
        }

        room = roomRepository.save(room);
        log.info("Room updated: {}", room.getId());
        return RoomResponse.fromEntity(room);
    }

    @Transactional(readOnly = true)
    public RoomResponse getRoomById(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room", "id", roomId));
        return RoomResponse.fromEntity(room);
    }

    @Transactional(readOnly = true)
    public Page<RoomResponse> getRoomsByHotel(Long hotelId, Pageable pageable) {
        // Verify hotel exists
        if (!hotelRepository.existsById(hotelId)) {
            throw new ResourceNotFoundException("Hotel", "id", hotelId);
        }

        return roomRepository.findByHotelIdAndIsActiveTrue(hotelId, pageable)
                .map(RoomResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<RoomResponse> filterRoomsByHotel(Long hotelId, Room.RoomType type,
                                                  BigDecimal minPrice, BigDecimal maxPrice, Integer guests,
                                                  Pageable pageable) {
        // Verify hotel exists
        if (!hotelRepository.existsById(hotelId)) {
            throw new ResourceNotFoundException("Hotel", "id", hotelId);
        }

        return roomRepository.filterRooms(hotelId, type, minPrice, maxPrice, guests, pageable)
                .map(RoomResponse::fromEntity);
    }

    public void deactivateRoom(Long roomId) {
        log.info("Deactivating room ID: {}", roomId);

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room", "id", roomId));

        room.setIsActive(false);
        roomRepository.save(room);
        log.info("Room deactivated: {}", roomId);
    }
}