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
import com.hotelease.repository.UserRepository;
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
    private final UserRepository userRepository;

    // PENDING booking hold period: 24 hours
    // During this time, the room is "unavailable" but payment is not yet processed
    private static final int PENDING_HOLD_HOURS = 24;

    // Max retry attempts for concurrent booking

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
        if (!room.getIsActive() || !room.getHotel().getIsActive()) {
            return AvailabilityResponse.unavailable(hotelId, roomId, "Room is not available");
        }

        // Count active conflicting bookings against room quantity
        if (isFullyBooked(room, checkIn, checkOut)) {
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

        // 1. Lock the room row using pessimistic lock
        Room room = roomRepository.findByIdForUpdate(request.getRoomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room", "id", request.getRoomId()));

        // 2. Verify room belongs to the hotel (if hotelId provided in request)
        // Note: Hotel validation is implicit via room-hotel relationship

        // 3. Check if room is active and has capacity
        if (!room.getIsActive() || !room.getHotel().getIsActive()) {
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
        if (isFullyBooked(room, request.getCheckIn(), request.getCheckOut())) {
            throw new BookingConflictException("Room is not available for selected dates");
        }

        // 5. Calculate price and create booking
        long nights = java.time.temporal.ChronoUnit.DAYS.between(request.getCheckIn(), request.getCheckOut());
        BigDecimal totalPrice = room.getPricePerNight().multiply(BigDecimal.valueOf(nights));

        String bookingRef = generateBookingReference();

        Booking booking = Booking.builder()
                .bookingReference(bookingRef)
                .user(userRepository.getReferenceById(userId))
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
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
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
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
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
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", bookingId));

        BookingStatus current = booking.getStatus();
        if (current == newStatus) {
            return BookingResponse.fromEntity(booking);
        }
        boolean allowed = switch (current) {
            case PENDING -> newStatus == BookingStatus.CONFIRMED || newStatus == BookingStatus.REJECTED
                    || newStatus == BookingStatus.CANCELLED;
            case CONFIRMED -> newStatus == BookingStatus.COMPLETED || newStatus == BookingStatus.CANCELLED;
            default -> false;
        };
        if (!allowed) {
            throw new IllegalStateException("Cannot change booking from " + current + " to " + newStatus);
        }
        if (newStatus == BookingStatus.CONFIRMED
                && !LocalDateTime.now().isBefore(booking.getCreatedAt().plusHours(PENDING_HOLD_HOURS))) {
            throw new IllegalStateException("Booking hold period expired - cannot confirm");
        }
        if (newStatus == BookingStatus.COMPLETED && LocalDate.now().isBefore(booking.getCheckOut())) {
            throw new IllegalStateException("The stay can be completed on or after check-out");
        }

        booking.setStatus(newStatus);
        if (newStatus == BookingStatus.CANCELLED) {
            booking.setCancelledAt(LocalDateTime.now());
            booking.setCancellationReason("Cancelled by administrator");
            paymentRepository.findByBookingId(bookingId).ifPresent(paymentService::refundPayment);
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

    private boolean isFullyBooked(Room room, LocalDate checkIn, LocalDate checkOut) {
        if (room.getQuantity() <= 0) {
            return true;
        }
        var changes = new java.util.TreeMap<LocalDate, Integer>();
        LocalDateTime cutoff = LocalDateTime.now().minusHours(PENDING_HOLD_HOURS);
        for (Booking booking : bookingRepository.findConflictingBookings(room.getId(), checkIn, checkOut)) {
            if (booking.getStatus() == BookingStatus.PENDING && !booking.getCreatedAt().isAfter(cutoff)) {
                continue;
            }
            LocalDate start = booking.getCheckIn().isBefore(checkIn) ? checkIn : booking.getCheckIn();
            LocalDate end = booking.getCheckOut().isAfter(checkOut) ? checkOut : booking.getCheckOut();
            changes.merge(start, 1, Integer::sum);
            changes.merge(end, -1, Integer::sum);
        }
        int occupied = 0;
        for (int change : changes.values()) {
            occupied += change;
            if (occupied >= room.getQuantity()) {
                return true;
            }
        }
        return false;
    }

    private String generateBookingReference() {
        return "HTL-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase(java.util.Locale.ROOT);
    }
}