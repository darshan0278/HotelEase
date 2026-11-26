package com.hotelease.controller.admin;

import com.hotelease.dto.request.BookingStatusRequest;
import com.hotelease.dto.response.BookingResponse;
import com.hotelease.entity.BookingStatus;
import com.hotelease.service.BookingService;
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
@RequestMapping("/api/admin/bookings")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class BookingAdminController {

    private final BookingService bookingService;

    @GetMapping
    public ResponseEntity<Page<BookingResponse>> list(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<BookingResponse> bookings;
        if (status != null) {
            bookings = bookingService.getBookingsByStatus(status, null, pageable);
        } else {
            bookings = bookingService.getAllBookingsForAdmin(pageable);
        }
        return ResponseEntity.ok(bookings);
    }

    @GetMapping("/{bookingId}")
    public ResponseEntity<BookingResponse> getById(@PathVariable Long bookingId) {
        BookingResponse booking = bookingService.getBookingById(bookingId, null, true);
        return ResponseEntity.ok(booking);
    }

    @PutMapping("/{bookingId}/status")
    public ResponseEntity<BookingResponse> updateStatus(
            @PathVariable Long bookingId,
            @Valid @RequestBody BookingStatusRequest request) {
        BookingResponse booking = bookingService.updateBookingStatus(bookingId, request.getStatus(), null);
        return ResponseEntity.ok(booking);
    }
}