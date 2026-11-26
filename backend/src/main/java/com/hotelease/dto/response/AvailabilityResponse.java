package com.hotelease.dto.response;

import lombok.*;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvailabilityResponse {
    private Long hotelId;
    private Long roomId;
    private String roomName;
    private String roomType;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private boolean available;
    private String reason;

    public static AvailabilityResponse available(Long hotelId, Long roomId, String roomName,
                                                    String roomType, LocalDate checkIn, LocalDate checkOut) {
        return AvailabilityResponse.builder()
                .hotelId(hotelId)
                .roomId(roomId)
                .roomName(roomName)
                .roomType(roomType)
                .checkIn(checkIn)
                .checkOut(checkOut)
                .available(true)
                .reason(null)
                .build();
    }

    public static AvailabilityResponse unavailable(Long hotelId, Long roomId, String reason) {
        return AvailabilityResponse.builder()
                .hotelId(hotelId)
                .roomId(roomId)
                .available(false)
                .reason(reason)
                .build();
    }
}