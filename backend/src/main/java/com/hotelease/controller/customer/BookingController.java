package com.hotelease.controller.customer;

import com.hotelease.dto.request.BookingRequest;
import com.hotelease.dto.request.PaymentRequest;
import com.hotelease.dto.response.AvailabilityResponse;
import com.hotelease.dto.response.BookingResponse;
import com.hotelease.dto.response.PaymentResponse;
import com.hotelease.entity.Payment;
import com.hotelease.service.BookingService;
import com.hotelease.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('CUSTOMER')")
public class BookingController {

    private final BookingService bookingService;
    private final PaymentService paymentService;

    @GetMapping("/my")
    public ResponseEntity<Page<BookingResponse>> getMyBookings(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        Long userId = getCurrentUserId();
        log.debug("Fetching bookings for user {}", userId);
        Page<BookingResponse> bookings = bookingService.getBookingsByCurrentUser(userId, pageable);
        return ResponseEntity.ok(bookings);
    }

    @GetMapping("/{bookingId}")
    public ResponseEntity<BookingResponse> getBookingById(@PathVariable Long bookingId) {
        Long userId = getCurrentUserId();
        BookingResponse booking = bookingService.getBookingById(bookingId, userId, false);
        return ResponseEntity.ok(booking);
    }

    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody BookingRequest request) {
        Long userId = getCurrentUserId();
        log.info("User {} creating booking for room {}", userId, request.getRoomId());
        BookingResponse booking = bookingService.createBooking(userId, request);
        return ResponseEntity.status(201).body(booking);
    }

    @PutMapping("/{bookingId}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable Long bookingId,
            @RequestParam(required = false) String reason) {
        Long userId = getCurrentUserId();
        String cancellationReason = reason != null ? reason : "Cancelled by customer";
        BookingResponse booking = bookingService.cancelBooking(bookingId, userId, cancellationReason);
        return ResponseEntity.ok(booking);
    }

    // Payment endpoints
    @PostMapping("/{bookingId}/payments")
    public ResponseEntity<PaymentResponse> createPayment(
            @PathVariable Long bookingId,
            @Valid @RequestBody PaymentRequest.Initiation request) {
        Long userId = getCurrentUserId();
        // Verify booking ownership
        bookingService.getBookingById(bookingId, userId, false);

        PaymentResponse payment = paymentService.createTestPayment(
                bookingId, Payment.PaymentMethod.valueOf(request.method().name()));
        return ResponseEntity.status(201).body(payment);
    }

    @PostMapping("/{bookingId}/payments/process")
    public ResponseEntity<PaymentResponse> processPayment(
            @PathVariable Long bookingId,
            @Valid @RequestBody PaymentRequest request) {
        Long userId = getCurrentUserId();
        bookingService.getBookingById(bookingId, userId, false);

        PaymentResponse payment = paymentService.processTestPayment(bookingId, request);
        return ResponseEntity.ok(payment);
    }

    @GetMapping("/{bookingId}/payments")
    public ResponseEntity<PaymentResponse> getPayment(@PathVariable Long bookingId) {
        Long userId = getCurrentUserId();
        bookingService.getBookingById(bookingId, userId, false);

        PaymentResponse payment = paymentService.getPaymentByBookingId(bookingId);
        return ResponseEntity.ok(payment);
    }

    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new SecurityException("Not authenticated");
        }
        // The User entity implements UserDetails, so getUsername() returns email
        // We need to extract the user ID from the authentication
        // This would typically be done via a custom UserDetails implementation
        // For now, using a helper approach
        return ((com.hotelease.entity.User) auth.getPrincipal()).getId();
    }
}