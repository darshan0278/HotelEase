package com.hotelease.controller.pub;

import com.hotelease.dto.response.AvailabilityResponse;
import com.hotelease.service.BookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/hotels/{hotelId}/rooms/{roomId}/availability")
@RequiredArgsConstructor
@Slf4j
public class AvailabilityController {

    private final BookingService bookingService;

    @GetMapping
    public ResponseEntity<AvailabilityResponse> checkAvailability(
            @PathVariable Long hotelId,
            @PathVariable Long roomId,
            @RequestParam LocalDate checkIn,
            @RequestParam LocalDate checkOut) {
        log.debug("Checking availability for hotel {} room {} from {} to {}", hotelId, roomId, checkIn, checkOut);
        AvailabilityResponse response = bookingService.checkAvailability(hotelId, roomId, checkIn, checkOut);
        return ResponseEntity.ok(response);
    }
}
