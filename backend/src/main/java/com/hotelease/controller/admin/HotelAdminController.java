package com.hotelease.controller.admin;

import com.hotelease.dto.request.HotelRequest;
import com.hotelease.dto.response.HotelResponse;
import com.hotelease.service.HotelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/hotels")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class HotelAdminController {

    private final HotelService hotelService;

    @PostMapping
    public ResponseEntity<HotelResponse> createHotel(@Valid @RequestBody HotelRequest request) {
        log.info("Admin creating hotel: {}", request.getName());
        HotelResponse response = hotelService.createHotel(request);
        return ResponseEntity.status(201).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<HotelResponse> updateHotel(@PathVariable Long id,
                                                     @Valid @RequestBody HotelRequest request) {
        log.info("Admin updating hotel ID: {}", id);
        HotelResponse response = hotelService.updateHotel(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivateHotel(@PathVariable Long id) {
        log.info("Admin deactivating hotel ID: {}", id);
        hotelService.deactivateHotel(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<Page<HotelResponse>> listHotels(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<HotelResponse> hotels;
        if (search != null && !search.isBlank()) {
            hotels = hotelService.searchHotels(search, pageable);
        } else {
            hotels = hotelService.getAllActiveHotels(pageable);
        }
        return ResponseEntity.ok(hotels);
    }
}