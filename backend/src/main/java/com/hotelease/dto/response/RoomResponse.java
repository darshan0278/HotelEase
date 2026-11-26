package com.hotelease.dto.response;

import com.hotelease.entity.Room;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomResponse {

    private Long id;
    private Long hotelId;
    private String hotelName;
    private String type;
    private String name;
    private String description;
    private BigDecimal pricePerNight;
    private Integer capacity;
    private Integer quantity;
    private List<String> amenities;
    private BigDecimal sizeSqm;
    private String bedType;
    private String viewType;
    private Boolean isActive;

    public static RoomResponse fromEntity(Room room) {
        return RoomResponse.builder()
                .id(room.getId())
                .hotelId(room.getHotel().getId())
                .hotelName(room.getHotel().getName())
                .type(room.getType().name())
                .name(room.getName())
                .description(room.getDescription())
                .pricePerNight(room.getPricePerNight())
                .capacity(room.getCapacity())
                .quantity(room.getQuantity())
                .amenities(room.getAmenities())
                .sizeSqm(room.getSizeSqm())
                .bedType(room.getBedType())
                .viewType(room.getViewType())
                .isActive(room.getIsActive())
                .build();
    }
}