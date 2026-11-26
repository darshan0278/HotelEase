package com.hotelease.service;

import com.hotelease.dto.request.HotelRequest;
import com.hotelease.dto.response.HotelResponse;
import com.hotelease.entity.Hotel;
import com.hotelease.exception.ResourceNotFoundException;
import com.hotelease.repository.HotelRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalTime;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class HotelService {

    private final HotelRepository hotelRepository;

    public HotelResponse createHotel(HotelRequest request) {
        log.info("Creating hotel: {}", request.getName());

        Hotel hotel = Hotel.builder()
                .name(request.getName())
                .description(request.getDescription())
                .address(request.getAddress())
                .city(request.getCity())
                .country(request.getCountry())
                .latitude(request.getLatitude() != null ? new BigDecimal(request.getLatitude()) : null)
                .longitude(request.getLongitude() != null ? new BigDecimal(request.getLongitude()) : null)
                .starRating(request.getStarRating())
                .phone(request.getPhone())
                .email(request.getEmail())
                .website(request.getWebsite())
                .checkInTime(parseTime(request.getCheckInTime()))
                .checkOutTime(parseTime(request.getCheckOutTime()))
                .cancellationPolicy(request.getCancellationPolicy())
                .isActive(true)
                .build();

        hotel = hotelRepository.save(hotel);
        log.info("Hotel created with ID: {}", hotel.getId());
        return HotelResponse.fromEntity(hotel);
    }

    public HotelResponse updateHotel(Long id, HotelRequest request) {
        log.info("Updating hotel ID: {}", id);

        Hotel hotel = hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", "id", id));

        hotel.setName(request.getName());
        hotel.setDescription(request.getDescription());
        hotel.setAddress(request.getAddress());
        hotel.setCity(request.getCity());
        hotel.setCountry(request.getCountry());
        hotel.setLatitude(request.getLatitude() != null ? new BigDecimal(request.getLatitude()) : null);
        hotel.setLongitude(request.getLongitude() != null ? new BigDecimal(request.getLongitude()) : null);
        hotel.setStarRating(request.getStarRating());
        hotel.setPhone(request.getPhone());
        hotel.setEmail(request.getEmail());
        hotel.setWebsite(request.getWebsite());
        hotel.setCheckInTime(parseTime(request.getCheckInTime()));
        hotel.setCheckOutTime(parseTime(request.getCheckOutTime()));
        hotel.setCancellationPolicy(request.getCancellationPolicy());

        hotel = hotelRepository.save(hotel);
        log.info("Hotel updated: {}", hotel.getId());
        return HotelResponse.fromEntity(hotel);
    }

    @Transactional(readOnly = true)
    public HotelResponse getHotelById(Long id) {
        Hotel hotel = hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", "id", id));
        return HotelResponse.fromEntity(hotel);
    }

    @Transactional(readOnly = true)
    public Page<HotelResponse> getAllActiveHotels(Pageable pageable) {
        return hotelRepository.findByIsActiveTrue(pageable)
                .map(HotelResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<HotelResponse> searchHotels(String keyword, Pageable pageable) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllActiveHotels(pageable);
        }
        return hotelRepository.searchHotels(keyword.trim(), pageable)
                .map(HotelResponse::fromEntity);
    }

    public void deactivateHotel(Long id) {
        log.info("Deactivating hotel ID: {}", id);

        Hotel hotel = hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", "id", id));

        hotel.setIsActive(false);
        hotelRepository.save(hotel);
        log.info("Hotel deactivated: {}", id);
    }

    private LocalTime parseTime(String timeStr) {
        if (timeStr == null || timeStr.isBlank()) {
            return LocalTime.of(14, 0);
        }
        try {
            return LocalTime.parse(timeStr);
        } catch (Exception e) {
            return LocalTime.of(14, 0);
        }
    }
}