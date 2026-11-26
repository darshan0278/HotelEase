package com.hotelease.controller.pub;

import com.hotelease.dto.response.HotelResponse;
import com.hotelease.service.HotelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/hotels")
@RequiredArgsConstructor
@Slf4j
public class HotelPublicController {

    private final HotelService hotelService;

    @GetMapping
    public ResponseEntity<Page<HotelResponse>> getAllHotels(
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        log.debug("Fetching all active hotels, page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());
        Page<HotelResponse> hotels = hotelService.getAllActiveHotels(pageable);
        return ResponseEntity.ok(hotels);
    }

    @GetMapping("/{id}")
    public ResponseEntity<HotelResponse> getHotelById(@PathVariable Long id) {
        log.debug("Fetching hotel by ID: {}", id);
        HotelResponse hotel = hotelService.getHotelById(id);
        return ResponseEntity.ok(hotel);
    }

    @GetMapping("/search")
    public ResponseEntity<Page<HotelResponse>> searchHotels(
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        log.debug("Searching hotels with keyword: {}", q);
        Page<HotelResponse> hotels = hotelService.searchHotels(q, pageable);
        return ResponseEntity.ok(hotels);
    }
}
