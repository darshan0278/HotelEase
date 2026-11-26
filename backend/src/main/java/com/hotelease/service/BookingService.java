package com.hotelease.service;

import com.hotelease.dto.request.BookingRequest;
import com.hotelease.dto.request.PaymentRequest;
import com.hotelease.dto.response.AvailabilityResponse;
import com.hotelease.dto.response.BookingResponse;
import com.hotelease.dto.response.PaymentResponse;
import com.hotelease.entity.*;
import com.hotelease.exception.ResourceNotFoundException;
import com.hotelease.exception.BookingConflictException;
import com.hotelease.repository.BookingRepository;
import com.hotelease.repository.RoomRepository;
import com.hotelease.repository.HotelRepository;
import com.hotelease.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;

    // PENDING booking hold period: 24 hours
    // During this time, the room is "unavailable" but payment is not yet processed
    private static final int PENDING_HOLD_HOURS = 24;

    // Max retry attempts for concurrent booking
    private static final int MAX_BOOKING_RETRIES = 3;

    @Transactional(readOnly = true)
    public AvailabilityResponse checkAvailability(Long hotelId, Long roomId,
                                                   LocalDate checkIn, LocalDate checkOut) {
        log.debug("Checking availability for room {} from {} to {}", roomId, checkIn, checkOut);

        // Validate dates
        if (checkIn == null || checkOut == null) {
            return AvailabilityResponse.unavailable(hotelId, roomId, "Check-in and check-out dates are required");
        }

        if (!checkOut.isAfter(checkIn)) {
            return AvailabilityResponse.unavailable(hotelId, roomId, "Check-out date must be after check-in date");
        }

        if (checkIn.isBefore(LocalDate.now())) {
            return AvailabilityResponse.unavailable(hotelId, roomId, "Check-in date cannot be in the past");
        }

        // Check if hotel exists
        if (!hotelRepository.existsById(hotelId)) {
            return AvailabilityResponse.unavailable(hotelId, roomId, "Hotel not found");
        }

        // Check if room exists and belongs to the hotel
        Room room = roomRepository.findById(roomId).orElse(null);
        if (room == null) {
            return AvailabilityResponse.unavailable(hotelId, roomId, "Room not found");
        }

        if (!room.getHotel().getId().equals(hotelId)) {
            return AvailabilityResponse.unavailable(hotelId, roomId, "Room does not belong to this hotel");
        }

        // Check if room is active
        if (!room.getIsActive()) {
            return AvailabilityResponse.unavailable(hotelId, roomId, "Room is not available");
        }

        // Count active conflicting bookings against room quantity
        var conflictingBookings = bookingRepository.findConflictingBookings(
                roomId, checkIn, checkOut);

        long activeConflicts = conflictingBookings.stream()
                .filter(b -> b.getStatus() != BookingStatus.PENDING ||
                        LocalDateTime.now().isBefore(b.getCreatedAt().plusHours(PENDING_HOLD_HOURS)))
                .count();

        if (room.getQuantity() <= 0 || activeConflicts >= room.getQuantity()) {
            return AvailabilityResponse.unavailable(hotelId, roomId,
                    "Room is already booked for selected dates");
        }

        return AvailabilityResponse.available(hotelId, roomId, room.getName(),
                room.getType().name(), checkIn, checkOut);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingResponse createBooking(Long userId, BookingRequest request) {
        log.info("Creating booking for user {} for room {}", userId, request.getRoomId());

        // Validate dates first
        if (!request.getCheckOut().isAfter(request.getCheckIn())) {
            throw new BookingConflictException("Check-out date must be after check-in date");
        }
        if (request.getCheckIn().isBefore(LocalDate.now())) {
            throw new BookingConflictException("Check-in date cannot be in the past");
        }

        // Retry loop for handling concurrent booking attempts
        int attempts = 0;
        while (attempts < MAX_BOOKING_RETRIES) {
            try {
                return createBookingWithLock(userId, request);
            } catch (BookingConflictException e) {
                // Conflict detected - don't retry, fail fast
                throw e;
            } catch (Exception e) {
                // For optimistic lock failures or deadlocks, retry
                attempts++;
                log.warn("Booking attempt {} failed, retrying... ({}/{})", attempts, attempts, MAX_BOOKING_RETRIES, e.getMessage());
                if (attempts >= MAX_BOOKING_RETRIES) {
                    throw new BookingConflictException("Unable to complete booking due to concurrent requests. Please try again.");
                }
                // Small delay before retry
                try {
                    Thread.sleep(50 * attempts);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new BookingConflictException("Booking interrupted");
                }
            }
        }
        throw new BookingConflictException("Unable to complete booking. Please try again.");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingResponse createBookingWithLock(Long userId, BookingRequest request) {
        log.info("Creating booking for user {} for room {}", userId, request.getRoomId());

        // 1. Lock the room row using pessimistic lock
        Room room = roomRepository.findByIdForUpdate(request.getRoomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room", "id", request.getRoomId()));

        // 2. Verify room belongs to the hotel (if hotelId provided in request)
        // Note: Hotel validation is implicit via room-hotel relationship

        // 3. Check if room is active and has capacity
        if (!room.getIsActive()) {
            throw new BookingConflictException("Selected room is not available");
        }
        if (request.getGuests() > room.getCapacity()) {
            throw new BookingConflictException("Guest count exceeds room capacity (" + room.getCapacity() + ")");
        }

        // 4. Validate dates
        if (!request.getCheckOut().isAfter(request.getCheckIn())) {
            throw new BookingConflictException("Check-out date must be after check-in date");
        }
        if (request.getCheckIn().isBefore(LocalDate.now())) {
            throw new BookingConflictException("Check-in date cannot be in the past");
        }

        // 5. Check for overlapping bookings WITH LOCK HELD against room quantity
        var conflictingBookings = bookingRepository.findConflictingBookings(
                request.getRoomId(), request.getCheckIn(), request.getCheckOut());

        long activeConflicts = conflictingBookings.stream()
                .filter(b -> b.getStatus() != BookingStatus.PENDING ||
                        LocalDateTime.now().isBefore(b.getCreatedAt().plusHours(PENDING_HOLD_HOURS)))
                .count();

        if (room.getQuantity() <= 0 || activeConflicts >= room.getQuantity()) {
            throw new BookingConflictException("Room is not available for selected dates");
        }

        // 5. Calculate price and create booking
        long nights = java.time.temporal.ChronoUnit.DAYS.between(request.getCheckIn(), request.getCheckOut());
        BigDecimal totalPrice = room.getPricePerNight().multiply(BigDecimal.valueOf(nights));

        String bookingRef = generateBookingReference();

        Booking booking = Booking.builder()
                .bookingReference(bookingRef)
                .user(com.hotelease.entity.User.builder().id(userId).build())
                .room(room)
                .checkIn(request.getCheckIn())
                .checkOut(request.getCheckOut())
                .guests(request.getGuests())
                .totalPrice(totalPrice)
                .specialRequests(request.getSpecialRequests())
                .status(BookingStatus.PENDING)
                .build();

        booking = bookingRepository.save(booking);
        log.info("Booking {} created with status PENDING", bookingRef);

        return BookingResponse.fromEntity(booking);
    }

    @Transactional
    public BookingResponse confirmBooking(Long bookingId, Long userId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", bookingId));

        if (!booking.getUser().getId().equals(userId)) {
            throw new SecurityException("Not authorized to confirm this booking");
        }

        // Check if booking is still within hold period
        if (booking.getStatus() == BookingStatus.PENDING) {
            LocalDateTime holdExpiry = booking.getCreatedAt().plusHours(PENDING_HOLD_HOURS);
            if (LocalDateTime.now().isAfter(holdExpiry)) {
                throw new IllegalStateException("Booking hold period expired - cannot confirm");
            }
        }

        booking.setStatus(BookingStatus.CONFIRMED);
        booking = bookingRepository.save(booking);

        return BookingResponse.fromEntity(booking);
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long bookingId, Long userId, boolean isAdmin) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", bookingId));

        if (!isAdmin && !booking.getUser().getId().equals(userId)) {
            throw new SecurityException("Not authorized to view this booking");
        }

        return BookingResponse.fromEntity(booking);
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> getBookingsByCurrentUser(Long userId, Pageable pageable) {
        return bookingRepository.findByUserId(userId, pageable)
                .map(BookingResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> getAllBookingsForAdmin(Pageable pageable) {
        return bookingRepository.findAll(pageable)
                .map(BookingResponse::fromEntity);
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, Long userId, String reason) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", bookingId));

        if (!booking.getUser().getId().equals(userId)) {
            throw new SecurityException("Not authorized to cancel this booking");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Booking is already cancelled");
        }

        if (booking.getCheckIn().isBefore(LocalDate.now().plusDays(1))) {
            throw new IllegalStateException("Cannot cancel booking within 24 hours of check-in");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancellationReason(reason);
        booking.setCancelledAt(LocalDateTime.now());
        booking = bookingRepository.save(booking);

        // Update payment status if payment exists
        paymentRepository.findByBookingId(bookingId).ifPresent(paymentService::refundPayment);

        return BookingResponse.fromEntity(booking);
    }

    @Transactional
    public BookingResponse updateBookingStatus(Long bookingId, BookingStatus newStatus, Long adminId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", bookingId));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Cannot change status of cancelled booking");
        }

        // Don't allow transitioning from PENDING to CONFIRMED if hold expired
        if (booking.getStatus() == BookingStatus.PENDING && newStatus == BookingStatus.CONFIRMED) {
            LocalDateTime holdExpiry = booking.getCreatedAt().plusHours(PENDING_HOLD_HOURS);
            if (LocalDateTime.now().isAfter(holdExpiry)) {
                throw new IllegalStateException("Booking hold period expired - cannot confirm");
            }
        }

        booking.setStatus(newStatus);
        booking = bookingRepository.save(booking);

        if (newStatus == BookingStatus.CONFIRMED) {
            paymentService.createTestPayment(bookingId, Payment.PaymentMethod.TEST_CARD);
        }

        return BookingResponse.fromEntity(booking);
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> getBookingsByStatus(BookingStatus status, Long adminId, Pageable pageable) {
        return bookingRepository.findByStatus(status, pageable)
                .map(BookingResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> searchBookings(String keyword, Long adminId, Pageable pageable) {
        return getAllBookingsForAdmin(pageable);
    }

    // Scheduled job to clean up expired PENDING bookings
    @Scheduled(fixedRate = 3600000) // Run every hour
    @Transactional
    public void cleanupExpiredPendingBookings() {
        log.debug("Running scheduled cleanup of expired PENDING bookings");
        LocalDateTime cutoff = LocalDateTime.now().minusHours(PENDING_HOLD_HOURS);

        List<Booking> expired = bookingRepository.findByStatusAndCreatedAtBefore(cutoff);

        if (!expired.isEmpty()) {
            for (Booking booking : expired) {
                booking.setStatus(BookingStatus.CANCELLED);
                booking.setCancellationReason("Auto-cancelled: payment hold expired after " + PENDING_HOLD_HOURS + " hours");
                booking.setCancelledAt(LocalDateTime.now());
            }
            bookingRepository.saveAll(expired);
            log.info("Auto-cancelled {} expired PENDING bookings", expired.size());
        }
    }

    private String generateBookingReference() {
        String timestamp = java.time.LocalDate.now().toString().replace("-", "");
        String random = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return "HTL-" + timestamp + "-" + random;
    }
}