package com.hotelease.dto.response;

import com.hotelease.entity.Hotel;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelResponse {

    private Long id;
    private String name;
    private String description;
    private String address;
    private String city;
    private String country;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private Integer starRating;
    private String phone;
    private String email;
    private String website;
    private LocalTime checkInTime;
    private LocalTime checkOutTime;
    private String cancellationPolicy;
    private Boolean isActive;
    private List<RoomSummary> rooms;

    public static HotelResponse fromEntity(Hotel hotel) {
        return HotelResponse.builder()
                .id(hotel.getId())
                .name(hotel.getName())
                .description(hotel.getDescription())
                .address(hotel.getAddress())
                .city(hotel.getCity())
                .country(hotel.getCountry())
                .latitude(hotel.getLatitude())
                .longitude(hotel.getLongitude())
                .starRating(hotel.getStarRating())
                .phone(hotel.getPhone())
                .email(hotel.getEmail())
                .website(hotel.getWebsite())
                .checkInTime(hotel.getCheckInTime())
                .checkOutTime(hotel.getCheckOutTime())
                .cancellationPolicy(hotel.getCancellationPolicy())
                .isActive(hotel.getIsActive())
                .rooms(hotel.getRooms() != null ?
                        hotel.getRooms().stream()
                                .map(RoomSummary::fromEntity)
                                .toList() : List.of())
                .build();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RoomSummary {
        private Long id;
        private String type;
        private String name;
        private BigDecimal pricePerNight;
        private Integer capacity;
        private Integer quantity;
        private Boolean isActive;

        public static RoomSummary fromEntity(com.hotelease.entity.Room room) {
            return RoomSummary.builder()
                    .id(room.getId())
                    .type(room.getType().name())
                    .name(room.getName())
                    .pricePerNight(room.getPricePerNight())
                    .capacity(room.getCapacity())
                    .quantity(room.getQuantity())
                    .isActive(room.getIsActive())
                    .build();
        }
    }
}