package com.hotelease;

import com.hotelease.dto.request.BookingRequest;
import com.hotelease.dto.request.PaymentRequest;
import com.hotelease.dto.response.AvailabilityResponse;
import com.hotelease.dto.response.BookingResponse;
import com.hotelease.entity.*;
import com.hotelease.exception.BookingConflictException;
import com.hotelease.exception.ResourceNotFoundException;
import com.hotelease.repository.BookingRepository;
import com.hotelease.repository.HotelRepository;
import com.hotelease.repository.RoomRepository;
import com.hotelease.repository.UserRepository;
import com.hotelease.service.BookingService;
import com.hotelease.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BookingServiceTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private HotelRepository hotelRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User testCustomer;
    private Hotel testHotel;
    private Room testRoom;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        roomRepository.deleteAll();
        hotelRepository.deleteAll();
        userRepository.deleteAll();

        testCustomer = User.builder()
                .email("customer@test.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Test Customer")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build();
        testCustomer = userRepository.save(testCustomer);

        testHotel = Hotel.builder()
                .name("Test Hotel")
                .address("123 Test Street")
                .city("Test City")
                .country("India")
                .isActive(true)
                .build();
        testHotel = hotelRepository.save(testHotel);

        testRoom = Room.builder()
                .hotel(testHotel)
                .type(Room.RoomType.DELUXE)
                .name("Deluxe Suite")
                .pricePerNight(new BigDecimal("15000"))
                .capacity(2)
                .quantity(1)
                .isActive(true)
                .build();
        testRoom = roomRepository.save(testRoom);
    }

    // ==================== AVAILABILITY TESTS ====================

    @Test
    void checkAvailability_RoomAvailable_ReturnsAvailable() {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(7);

        AvailabilityResponse response = bookingService.checkAvailability(
                testHotel.getId(), testRoom.getId(), checkIn, checkOut);

        assertTrue(response.isAvailable(), response.getReason());
        assertEquals(testHotel.getId(), response.getHotelId());
        assertEquals(testRoom.getId(), response.getRoomId());
        assertNull(response.getReason());
    }

    @Test
    void checkAvailability_RoomHasConfirmedBooking_ReturnsUnavailable() {
        // Create a confirmed booking
        Booking existing = Booking.builder()
                .bookingReference("HTL-20250101-ABC123")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.CONFIRMED)
                .build();
        bookingRepository.save(existing);

        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(7);

        AvailabilityResponse response = bookingService.checkAvailability(
                testHotel.getId(), testRoom.getId(), checkIn, checkOut);

        assertFalse(response.isAvailable());
        assertEquals("Room is already booked for selected dates", response.getReason());
    }

    @Test
    void checkAvailability_RoomHasPendingBookingWithinHold_ReturnsUnavailable() {
        // Create a PENDING booking (within hold period)
        Booking pending = Booking.builder()
                .bookingReference("HTL-20250101-PENDING")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.PENDING)
                .build();
        bookingRepository.save(pending);

        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(7);

        AvailabilityResponse response = bookingService.checkAvailability(
                testHotel.getId(), testRoom.getId(), checkIn, checkOut);

        assertFalse(response.isAvailable());
    }

    @Test
    void checkAvailability_DisjointReservationsLeaveSecondUnitAvailable() {
        testRoom.setQuantity(2);
        roomRepository.saveAndFlush(testRoom);
        LocalDate arrival = LocalDate.now().plusDays(10);
        for (int offset : new int[]{0, 2}) {
            bookingRepository.save(Booking.builder()
                    .bookingReference("DISJOINT-" + offset)
                    .user(testCustomer)
                    .room(testRoom)
                    .checkIn(arrival.plusDays(offset))
                    .checkOut(arrival.plusDays(offset + 2))
                    .totalPrice(new BigDecimal("30000"))
                    .status(BookingStatus.CONFIRMED)
                    .build());
        }
        assertTrue(bookingService.checkAvailability(
                testHotel.getId(), testRoom.getId(), arrival, arrival.plusDays(4)).isAvailable());
    }

    @Test
    void checkAvailability_RoomHasExpiredPendingBooking_ReturnsAvailable() {
        // Create an EXPIRED PENDING booking (older than 24 hours)
        Booking expired = Booking.builder()
                .bookingReference("HTL-20250101-EXPIRED")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.PENDING)
                .build();
        expired = bookingRepository.saveAndFlush(expired);
        entityManager.createNativeQuery("UPDATE bookings SET created_at = CURRENT_TIMESTAMP - INTERVAL 2 DAY WHERE id = :id")
                .setParameter("id", expired.getId())
                .executeUpdate();
        entityManager.clear();
        assertTrue(bookingRepository.findById(expired.getId()).orElseThrow().getCreatedAt().isBefore(LocalDateTime.now().minusHours(24)));

        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(7);

        AvailabilityResponse response = bookingService.checkAvailability(
                testHotel.getId(), testRoom.getId(), checkIn, checkOut);

        assertTrue(response.isAvailable(), response.getReason());
    }

    @Test
    void checkAvailability_OverlappingDates_ReturnsUnavailable() {
        // Existing booking: 5-10
        Booking existing = Booking.builder()
                .bookingReference("HTL-20250101-EXIST")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(10))
                .guests(2)
                .totalPrice(new BigDecimal("75000"))
                .status(BookingStatus.CONFIRMED)
                .build();
        bookingRepository.save(existing);

        // New request: 8-12 (overlaps with 5-10)
        LocalDate checkIn = LocalDate.now().plusDays(8);
        LocalDate checkOut = LocalDate.now().plusDays(12);

        AvailabilityResponse response = bookingService.checkAvailability(
                testHotel.getId(), testRoom.getId(), checkIn, checkOut);

        assertFalse(response.isAvailable());
    }

    @Test
    void checkAvailability_NonOverlappingDates_ReturnsAvailable() {
        // Existing booking: 5-10
        Booking existing = Booking.builder()
                .bookingReference("HTL-20250101-EXIST")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(10))
                .guests(2)
                .totalPrice(new BigDecimal("75000"))
                .status(BookingStatus.CONFIRMED)
                .build();
        bookingRepository.save(existing);

        // New request: 12-15 (after existing booking ends)
        LocalDate checkIn = LocalDate.now().plusDays(12);
        LocalDate checkOut = LocalDate.now().plusDays(15);

        AvailabilityResponse response = bookingService.checkAvailability(
                testHotel.getId(), testRoom.getId(), checkIn, checkOut);

        assertTrue(response.isAvailable(), response.getReason());
    }

    @Test
    void checkAvailability_InvalidDates_ReturnsUnavailable() {
        LocalDate checkIn = LocalDate.now().plusDays(10);
        LocalDate checkOut = LocalDate.now().plusDays(5); // Check-out before check-in

        AvailabilityResponse response = bookingService.checkAvailability(
                testHotel.getId(), testRoom.getId(), checkIn, checkOut);

        assertFalse(response.isAvailable());
        assertEquals("Check-out date must be after check-in date", response.getReason());
    }

    @Test
    void checkAvailability_CheckInInPast_ReturnsUnavailable() {
        LocalDate checkIn = LocalDate.now().minusDays(1);
        LocalDate checkOut = LocalDate.now().plusDays(1);

        AvailabilityResponse response = bookingService.checkAvailability(
                testHotel.getId(), testRoom.getId(), checkIn, checkOut);

        assertFalse(response.isAvailable());
        assertEquals("Check-in date cannot be in the past", response.getReason());
    }

    // ==================== BOOKING CREATION TESTS ====================

    @Test
    void createBooking_Success_CreatesPendingBooking() {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(7);

        BookingRequest request = BookingRequest.builder()
                .roomId(testRoom.getId())
                .checkIn(checkIn)
                .checkOut(checkOut)
                .guests(2)
                .build();

        BookingResponse response = bookingService.createBooking(testCustomer.getId(), request);

        assertNotNull(response.getId());
        assertNotNull(response.getBookingReference());
        assertEquals(BookingStatus.PENDING, response.getStatus());
        assertEquals(testCustomer.getId(), response.getUserId());
        assertEquals(testRoom.getId(), response.getRoomId());
        assertEquals(2, response.getTotalNights());
        assertEquals(new BigDecimal("30000"), response.getTotalPrice());
    }

    @Test
    void createBooking_RoomAlreadyBooked_ThrowsConflictException() {
        // Create existing confirmed booking
        Booking existing = Booking.builder()
                .bookingReference("HTL-20250101-EXIST")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.CONFIRMED)
                .build();
        bookingRepository.save(existing);

        // Try to create overlapping booking
        BookingRequest request = BookingRequest.builder()
                .roomId(testRoom.getId())
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .build();

        assertThrows(BookingConflictException.class, () ->
                bookingService.createBooking(testCustomer.getId(), request));
    }

    @Test
    void createBooking_CalculatesPriceCorrectly() {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(8); // 3 nights

        BookingRequest request = BookingRequest.builder()
                .roomId(testRoom.getId())
                .checkIn(checkIn)
                .checkOut(checkOut)
                .guests(1)
                .build();

        BookingResponse response = bookingService.createBooking(testCustomer.getId(), request);

        // 3 nights * 15000 = 45000
        assertEquals(new BigDecimal("45000"), response.getTotalPrice());
        assertEquals(3, response.getTotalNights());
    }

    // ==================== BOOKING CANCELLATION TESTS ====================

    @Test
    void cancelBooking_Owner_CancelsSuccessfully() {
        Booking booking = bookingRepository.save(Booking.builder()
                .bookingReference("HTL-20250101-CANCEL")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.PENDING)
                .build());

        BookingResponse response = bookingService.cancelBooking(booking.getId(), testCustomer.getId(), "Changed plans");

        assertEquals(BookingStatus.CANCELLED, response.getStatus());
        assertEquals("Changed plans", response.getCancellationReason());
    }

    @Test
    void cancelBooking_NotOwner_ThrowsSecurityException() {
        User otherUser = userRepository.save(User.builder()
                .email("other@test.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Other User")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build());

        Booking booking = bookingRepository.save(Booking.builder()
                .bookingReference("HTL-20250101-OWNER")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.PENDING)
                .build());

        assertThrows(SecurityException.class, () ->
                bookingService.cancelBooking(booking.getId(), otherUser.getId(), "Not owner"));
    }

    @Test
    void cancelBooking_Within24HoursOfCheckIn_ThrowsException() {
        Booking booking = bookingRepository.save(Booking.builder()
                .bookingReference("HTL-20250101-LASTMIN")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now()) // Same day is within 24 hours
                .checkOut(LocalDate.now().plusDays(3))
                .guests(2)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.PENDING)
                .build());

        assertThrows(IllegalStateException.class, () ->
                bookingService.cancelBooking(booking.getId(), testCustomer.getId(), "Too late"));
    }

    // ==================== BOOKING RETRIEVAL TESTS ====================

    @Test
    void getBookingById_Owner_ReturnsBooking() {
        Booking booking = bookingRepository.save(Booking.builder()
                .bookingReference("HTL-20250101-GET")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.PENDING)
                .build());

        BookingResponse response = bookingService.getBookingById(booking.getId(), testCustomer.getId(), false);

        assertEquals(booking.getId(), response.getId());
        assertEquals(testCustomer.getId(), response.getUserId());
    }

    @Test
    void getBookingById_NotOwner_ThrowsSecurityException() {
        User otherUser = userRepository.save(User.builder()
                .email("other@test.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Other User")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build());

        Booking booking = bookingRepository.save(Booking.builder()
                .bookingReference("HTL-20250101-PRIVATE")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.PENDING)
                .build());

        assertThrows(SecurityException.class, () ->
                bookingService.getBookingById(booking.getId(), otherUser.getId(), false));
    }

    // ==================== PAYMENT TESTS ====================

    @Test
    void processPayment_TestCardSuccess() {
        Booking booking = bookingRepository.save(Booking.builder()
                .bookingReference("HTL-20250101-PAY")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.PENDING)
                .build());

        PaymentRequest request = PaymentRequest.builder()
                .method(PaymentRequest.PaymentMethod.TEST_CARD)
                .outcome(PaymentRequest.Outcome.APPROVED)
                .build();

        paymentService.createTestPayment(booking.getId(), com.hotelease.entity.Payment.PaymentMethod.TEST_CARD);
        var payment = paymentService.processTestPayment(booking.getId(), request);

        assertEquals(com.hotelease.entity.PaymentStatus.SUCCESS, payment.getStatus());
        assertNotNull(payment.getTransactionId());
    }

    @Test
    void processPayment_TestCardFailure() {
        Booking booking = bookingRepository.save(Booking.builder()
                .bookingReference("HTL-20250101-PAYFAIL")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.PENDING)
                .build());

        PaymentRequest request = PaymentRequest.builder()
                .method(PaymentRequest.PaymentMethod.TEST_CARD)
                .outcome(PaymentRequest.Outcome.DECLINED)
                .build();

        paymentService.createTestPayment(booking.getId(), com.hotelease.entity.Payment.PaymentMethod.TEST_CARD);
        var payment = paymentService.processTestPayment(booking.getId(), request);

        assertEquals(com.hotelease.entity.PaymentStatus.FAILED, payment.getStatus());
        assertNotNull(payment.getFailureReason());
    }

    // ==================== ADMIN TESTS ====================

    @Test
    void admin_GetAllBookings_ReturnsAll() {
        // Create bookings for different users
        User user2 = User.builder()
                .email("user2@test.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("User Two")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build();
        user2 = userRepository.save(user2);

        bookingRepository.save(Booking.builder()
                .bookingReference("HTL-ADMIN-1")
                .user(testCustomer)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.PENDING)
                .build());

        bookingRepository.save(Booking.builder()
                .bookingReference("HTL-ADMIN-2")
                .user(user2)
                .room(testRoom)
                .checkIn(LocalDate.now().plusDays(10))
                .checkOut(LocalDate.now().plusDays(12))
                .guests(1)
                .totalPrice(new BigDecimal("30000"))
                .status(BookingStatus.CONFIRMED)
                .build());

        // Admin can see all
        var bookings = bookingService.getAllBookingsForAdmin(org.springframework.data.domain.Pageable.unpaged());
        assertEquals(2, bookings.getTotalElements());
    }
}