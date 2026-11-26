package com.hotelease;

import com.hotelease.dto.request.HotelRequest;
import com.hotelease.dto.request.RoomRequest;
import com.hotelease.dto.response.HotelResponse;
import com.hotelease.dto.response.RoomResponse;
import com.hotelease.entity.Role;
import com.hotelease.entity.User;
import com.hotelease.repository.HotelRepository;
import com.hotelease.repository.RoomRepository;
import com.hotelease.repository.UserRepository;
import com.hotelease.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class HotelManagementTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private HotelRepository hotelRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    private String adminToken;
    private String customerToken;

    @BeforeEach
    void setUp() {
        roomRepository.deleteAll();
        hotelRepository.deleteAll();
        userRepository.deleteAll();

        // Create admin user
        User admin = User.builder()
                .email("admin@test.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Admin User")
                .role(Role.ADMIN)
                .isActive(true)
                .emailVerified(true)
                .build();
        userRepository.save(admin);
        adminToken = jwtUtil.generateAccessToken(admin);

        // Create customer user
        User customer = User.builder()
                .email("customer@test.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Customer User")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build();
        userRepository.save(customer);
        customerToken = jwtUtil.generateAccessToken(customer);
    }

    // ==================== HOTEL TESTS ====================

    @Test
    void admin_CanCreateHotel() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/admin/hotels")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Test Hotel",
                                    "description": "A test hotel",
                                    "address": "123 Test Street",
                                    "city": "Test City",
                                    "country": "India",
                                    "starRating": 4,
                                    "phone": "+1234567890",
                                    "email": "hotel@test.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Test Hotel"))
                .andExpect(jsonPath("$.city").value("Test City"))
                .andExpect(jsonPath("$.starRating").value(4))
                .andExpect(jsonPath("$.isActive").value(true))
                .andReturn();

        assertEquals(1, hotelRepository.count());
    }

    @Test
    void customer_CannotCreateHotel() throws Exception {
        mockMvc.perform(post("/api/admin/hotels")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Test Hotel",
                                    "address": "123 Test Street",
                                    "city": "Test City"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticated_CannotCreateHotel() throws Exception {
        mockMvc.perform(post("/api/admin/hotels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Test Hotel",
                                    "address": "123 Test Street",
                                    "city": "Test City"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void admin_CanUpdateHotel() throws Exception {
        // Create hotel first
        var hotel = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Original Hotel")
                .address("123 Original St")
                .city("Original City")
                .country("India")
                .isActive(true)
                .build());

        mockMvc.perform(put("/api/admin/hotels/" + hotel.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Updated Hotel",
                                    "address": "456 Updated Ave",
                                    "city": "Updated City",
                                    "starRating": 5
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Hotel"))
                .andExpect(jsonPath("$.city").value("Updated City"))
                .andExpect(jsonPath("$.starRating").value(5));
    }

    @Test
    void admin_CanDeactivateHotel() throws Exception {
        var hotel = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("To Deactivate")
                .address("123 Deactivate St")
                .city("Deactivate City")
                .country("India")
                .isActive(true)
                .build());

        mockMvc.perform(delete("/api/admin/hotels/" + hotel.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        var deactivated = hotelRepository.findById(hotel.getId());
        assertTrue(deactivated.isPresent());
        assertFalse(deactivated.get().getIsActive());
    }

    @Test
    void public_CanBrowseActiveHotels() throws Exception {
        // Create active and inactive hotels
        hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Active Hotel")
                .address("123 Active St")
                .city("Active City")
                .country("India")
                .isActive(true)
                .build());

        hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Inactive Hotel")
                .address("123 Inactive St")
                .city("Inactive City")
                .country("India")
                .isActive(false)
                .build());

        mockMvc.perform(get("/api/hotels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Active Hotel"));
    }

    @Test
    void public_CanSearchHotels() throws Exception {
        hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Grand Palace")
                .address("123 Palace St")
                .city("Delhi")
                .country("India")
                .isActive(true)
                .build());

        hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Sea View Resort")
                .address("456 Beach Ave")
                .city("Mumbai")
                .country("India")
                .isActive(true)
                .build());

        // Search by name
        mockMvc.perform(get("/api/hotels/search").param("q", "Palace"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Grand Palace"));

        // Search by city
        mockMvc.perform(get("/api/hotels/search").param("q", "Mumbai"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Sea View Resort"));
    }

    @Test
    void hotel_Pagination() throws Exception {
        for (int i = 1; i <= 25; i++) {
            hotelRepository.save(com.hotelease.entity.Hotel.builder()
                    .name("Hotel " + i)
                    .address("Address " + i)
                    .city("City " + i)
                    .country("India")
                    .isActive(true)
                    .build());
        }

        // Page 0, size 10
        mockMvc.perform(get("/api/hotels").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(3));

        // Page 1, size 10
        mockMvc.perform(get("/api/hotels").param("page", "1").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10));

        // Page 2, size 10
        mockMvc.perform(get("/api/hotels").param("page", "2").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5));
    }

    @Test
    void hotel_Sorting() throws Exception {
        hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Zebra Hotel")
                .address("Z St")
                .city("Z City")
                .country("India")
                .isActive(true)
                .build());

        hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Alpha Hotel")
                .address("A St")
                .city("A City")
                .country("India")
                .isActive(true)
                .build());

        mockMvc.perform(get("/api/hotels").param("sort", "name,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Alpha Hotel"))
                .andExpect(jsonPath("$.content[1].name").value("Zebra Hotel"));
    }

    @Test
    void hotel_Validation_RequiredFields() throws Exception {
        mockMvc.perform(post("/api/admin/hotels")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "",
                                    "address": "123 St",
                                    "city": ""
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void hotel_Validation_StarRatingRange() throws Exception {
        mockMvc.perform(post("/api/admin/hotels")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Test Hotel",
                                    "address": "123 St",
                                    "city": "Test City",
                                    "starRating": 6
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    // ==================== ROOM TESTS ====================

    @Test
    void admin_CanCreateRoom() throws Exception {
        var hotel = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Hotel with Rooms")
                .address("123 Hotel St")
                .city("Hotel City")
                .country("India")
                .isActive(true)
                .build());

        MvcResult result = mockMvc.perform(post("/api/admin/hotels/" + hotel.getId() + "/rooms")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "type": "DELUXE",
                                    "name": "Deluxe Suite",
                                    "description": "Spacious deluxe room",
                                    "pricePerNight": 15000.00,
                                    "capacity": 2,
                                    "quantity": 5,
                                    "amenities": ["WiFi", "AC", "TV"],
                                    "bedType": "King",
                                    "viewType": "City"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("DELUXE"))
                .andExpect(jsonPath("$.name").value("Deluxe Suite"))
                .andExpect(jsonPath("$.pricePerNight").value(15000.00))
                .andExpect(jsonPath("$.capacity").value(2))
                .andExpect(jsonPath("$.quantity").value(5))
                .andReturn();

        assertEquals(1, roomRepository.count());
    }

    @Test
    void room_PriceValidation() throws Exception {
        var hotel = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Test Hotel")
                .address("123 St")
                .city("Test City")
                .country("India")
                .isActive(true)
                .build());

        mockMvc.perform(post("/api/admin/hotels/" + hotel.getId() + "/rooms")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "type": "SINGLE",
                                    "pricePerNight": -100
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void room_CapacityValidation() throws Exception {
        var hotel = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Test Hotel")
                .address("123 St")
                .city("Test City")
                .country("India")
                .isActive(true)
                .build());

        mockMvc.perform(post("/api/admin/hotels/" + hotel.getId() + "/rooms")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "type": "SINGLE",
                                    "pricePerNight": 1000,
                                    "capacity": 15
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void admin_CanUpdateRoom() throws Exception {
        var hotel = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Hotel for Room Update")
                .address("123 St")
                .city("Test City")
                .country("India")
                .isActive(true)
                .build());

        var room = roomRepository.save(com.hotelease.entity.Room.builder()
                .hotel(hotel)
                .type(com.hotelease.entity.Room.RoomType.SINGLE)
                .name("Single Room")
                .pricePerNight(new BigDecimal("5000"))
                .capacity(1)
                .quantity(10)
                .isActive(true)
                .build());

        mockMvc.perform(put("/api/admin/hotels/" + hotel.getId() + "/rooms/" + room.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Updated Single Room",
                                    "pricePerNight": 6000,
                                    "capacity": 2
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Single Room"))
                .andExpect(jsonPath("$.pricePerNight").value(6000))
                .andExpect(jsonPath("$.capacity").value(2));
    }

    @Test
    void admin_CanDeactivateRoom() throws Exception {
        var hotel = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Hotel for Room Deactivate")
                .address("123 St")
                .city("Test City")
                .country("India")
                .isActive(true)
                .build());

        var room = roomRepository.save(com.hotelease.entity.Room.builder()
                .hotel(hotel)
                .type(com.hotelease.entity.Room.RoomType.SINGLE)
                .name("Single Room")
                .pricePerNight(new BigDecimal("5000"))
                .capacity(1)
                .quantity(10)
                .isActive(true)
                .build());

        mockMvc.perform(delete("/api/admin/hotels/" + hotel.getId() + "/rooms/" + room.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        var deactivated = roomRepository.findById(room.getId());
        assertTrue(deactivated.isPresent());
        assertFalse(deactivated.get().getIsActive());
    }

    @Test
    void public_CanBrowseRoomsForHotel() throws Exception {
        var hotel = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Hotel with Public Rooms")
                .address("123 St")
                .city("Test City")
                .country("India")
                .isActive(true)
                .build());

        roomRepository.save(com.hotelease.entity.Room.builder()
                .hotel(hotel)
                .type(com.hotelease.entity.Room.RoomType.SINGLE)
                .name("Single Room")
                .pricePerNight(new BigDecimal("5000"))
                .capacity(1)
                .quantity(5)
                .isActive(true)
                .build());

        roomRepository.save(com.hotelease.entity.Room.builder()
                .hotel(hotel)
                .type(com.hotelease.entity.Room.RoomType.DELUXE)
                .name("Deluxe Room")
                .pricePerNight(new BigDecimal("15000"))
                .capacity(2)
                .quantity(3)
                .isActive(false)
                .build());

        mockMvc.perform(get("/api/hotels/" + hotel.getId() + "/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].type").value("SINGLE"));
    }

    @Test
    void public_CanGetRoomById() throws Exception {
        var hotel = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Hotel for Room Get")
                .address("123 St")
                .city("Test City")
                .country("India")
                .isActive(true)
                .build());

        var room = roomRepository.save(com.hotelease.entity.Room.builder()
                .hotel(hotel)
                .type(com.hotelease.entity.Room.RoomType.SUITE)
                .name("Suite Room")
                .pricePerNight(new BigDecimal("25000"))
                .capacity(3)
                .quantity(2)
                .isActive(true)
                .build());

        mockMvc.perform(get("/api/hotels/" + hotel.getId() + "/rooms/" + room.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(room.getId()))
                .andExpect(jsonPath("$.name").value("Suite Room"))
                .andExpect(jsonPath("$.type").value("SUITE"));
    }

    @Test
    void room_NotFound_Returns404() throws Exception {
        var hotel = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Hotel")
                .address("123 St")
                .city("Test City")
                .country("India")
                .isActive(true)
                .build());

        mockMvc.perform(get("/api/hotels/" + hotel.getId() + "/rooms/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void hotel_NotFound_Returns404() throws Exception {
        mockMvc.perform(get("/api/hotels/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void room_RoomBelongsToHotel_Validation() throws Exception {
        var hotel1 = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Hotel 1")
                .address("123 St")
                .city("City 1")
                .country("India")
                .isActive(true)
                .build());

        var hotel2 = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Hotel 2")
                .address("456 Ave")
                .city("City 2")
                .country("India")
                .isActive(true)
                .build());

        var room = roomRepository.save(com.hotelease.entity.Room.builder()
                .hotel(hotel1)
                .type(com.hotelease.entity.Room.RoomType.SINGLE)
                .name("Single Room")
                .pricePerNight(new BigDecimal("5000"))
                .capacity(1)
                .quantity(5)
                .isActive(true)
                .build());

        // Try to access room from hotel2 - should fail
        mockMvc.perform(put("/api/admin/hotels/" + hotel2.getId() + "/rooms/" + room.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Hacked"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void customer_CannotCreateRoom() throws Exception {
        var hotel = hotelRepository.save(com.hotelease.entity.Hotel.builder()
                .name("Hotel")
                .address("123 St")
                .city("Test City")
                .country("India")
                .isActive(true)
                .build());

        mockMvc.perform(post("/api/admin/hotels/" + hotel.getId() + "/rooms")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "type": "SINGLE",
                                    "pricePerNight": 1000
                                }
                                """))
                .andExpect(status().isForbidden());
    }
}