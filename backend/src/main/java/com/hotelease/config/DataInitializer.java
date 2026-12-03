package com.hotelease.config;

import com.hotelease.entity.Hotel;
import com.hotelease.entity.Room;
import com.hotelease.repository.HotelRepository;
import com.hotelease.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@Profile({"dev", "demo"})
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;

    @Override
    public void run(String... args) {
        if (hotelRepository.count() == 0) {
            Hotel grand = hotelRepository.save(Hotel.builder()
                    .name("The Grand Palace Hotel")
                    .description("Luxury 5-star stay in the heart of Mumbai with ocean views, spa, and rooftop dining.")
                    .address("12 Marine Drive")
                    .city("Mumbai")
                    .country("India")
                    .starRating(5)
                    .phone("+912212345678")
                    .email("info@grandpalace.in")
                    .isActive(true)
                    .build());

            Hotel serene = hotelRepository.save(Hotel.builder()
                    .name("Serene Valley Resort")
                    .description("Peaceful hillside retreat surrounded by tea gardens and mountain trails.")
                    .address("45 Hilltop Road")
                    .city("Munnar")
                    .country("India")
                    .starRating(4)
                    .phone("+914865123456")
                    .email("stay@serenevalley.in")
                    .isActive(true)
                    .build());

            Hotel urban = hotelRepository.save(Hotel.builder()
                    .name("Urban Nest Suites")
                    .description("Modern business hotel near the tech corridor with high-speed Wi-Fi and co-working lounge.")
                    .address("88 MG Road")
                    .city("Bengaluru")
                    .country("India")
                    .starRating(4)
                    .phone("+918012345678")
                    .email("hello@urbannest.in")
                    .isActive(true)
                    .build());

            roomRepository.saveAll(List.of(
                    Room.builder()
                            .hotel(grand)
                            .type(Room.RoomType.DELUXE)
                            .name("Ocean View Deluxe")
                            .description("Spacious king room overlooking Marine Drive.")
                            .pricePerNight(new BigDecimal("8500.00"))
                            .capacity(2)
                            .quantity(5)
                            .amenities(List.of("WiFi", "AC", "Breakfast", "Ocean View"))
                            .isActive(true)
                            .build(),
                    Room.builder()
                            .hotel(serene)
                            .type(Room.RoomType.SUITE)
                            .name("Valley Suite")
                            .description("Private balcony suite with panoramic valley views.")
                            .pricePerNight(new BigDecimal("6200.00"))
                            .capacity(3)
                            .quantity(4)
                            .amenities(List.of("WiFi", "Balcony", "Fireplace", "Breakfast"))
                            .isActive(true)
                            .build(),
                    Room.builder()
                            .hotel(urban)
                            .type(Room.RoomType.DOUBLE)
                            .name("Executive Double")
                            .description("Ergonomic workspace and queen bed for business travelers.")
                            .pricePerNight(new BigDecimal("4500.00"))
                            .capacity(2)
                            .quantity(8)
                            .amenities(List.of("WiFi", "AC", "Workspace", "Gym Access"))
                            .isActive(true)
                            .build()
            ));
            log.info("Seeded sample hotels and rooms.");
        }
    }
}
