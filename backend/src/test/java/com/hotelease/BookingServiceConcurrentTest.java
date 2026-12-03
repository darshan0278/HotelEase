package com.hotelease;

import com.hotelease.dto.request.BookingRequest;
import com.hotelease.entity.*;
import com.hotelease.exception.BookingConflictException;
import com.hotelease.repository.BookingRepository;
import com.hotelease.repository.HotelRepository;
import com.hotelease.repository.RoomRepository;
import com.hotelease.repository.UserRepository;
import com.hotelease.service.BookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class BookingServiceConcurrentTest {

    @Autowired
    private BookingService bookingService;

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

    @AfterEach
    void removeCommittedFixtures() {
        bookingRepository.deleteAll(bookingRepository.findByUserId(testCustomer.getId()));
        roomRepository.deleteById(testRoom.getId());
        hotelRepository.deleteById(testHotel.getId());
        userRepository.deleteById(testCustomer.getId());
    }

    @Test
    void concurrentBookingAttempts_OnlyOneSucceeds() throws InterruptedException, ExecutionException, TimeoutException {
        // Setup: room available for Jan 15-17
        BookingRequest request = BookingRequest.builder()
                .roomId(testRoom.getId())
                .checkIn(LocalDate.now().plusDays(5))
                .checkOut(LocalDate.now().plusDays(7))
                .guests(2)
                .build();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(2);

        Callable<Boolean> task = () -> {
            latch.countDown();
            latch.await(); // Start simultaneously
            try {
                bookingService.createBooking(testCustomer.getId(), request);
                return true;
            } catch (BookingConflictException e) {
                return false;
            }
        };

        Future<Boolean> f1 = executor.submit(task);
        Future<Boolean> f2 = executor.submit(task);

        boolean r1 = f1.get(15, TimeUnit.SECONDS);
        boolean r2 = f2.get(15, TimeUnit.SECONDS);

        // Exactly one should succeed
        assertTrue(r1 ^ r2, "Exactly one booking should have succeeded");
        assertEquals(1, bookingRepository.count());
    }
}