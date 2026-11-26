package com.hotelease.controller.admin;

import com.hotelease.dto.response.DashboardStats;
import com.hotelease.entity.BookingStatus;
import com.hotelease.entity.Role;
import com.hotelease.repository.BookingRepository;
import com.hotelease.repository.HotelRepository;
import com.hotelease.repository.RoomRepository;
import com.hotelease.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class DashboardController {

    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<DashboardStats> getDashboardStats(Authentication authentication) {
        if (authentication == null || authentication.getAuthorities().stream()
                .noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            return ResponseEntity.status(403).body(null);
        }

        long totalHotels = hotelRepository.count();
        long totalRooms = roomRepository.count();
        long totalCustomers = userRepository.countByRole(Role.CUSTOMER);
        long totalBookings = bookingRepository.count();
        long pendingBookings = bookingRepository.countByStatus(BookingStatus.PENDING);
        long confirmedBookings = bookingRepository.countByStatus(BookingStatus.CONFIRMED);

        // Calculate revenue from successful payments
        double revenue = bookingRepository.findByStatus(BookingStatus.CONFIRMED)
                .stream()
                .mapToDouble(b -> b.getTotalPrice() != null ? b.getTotalPrice().doubleValue() : 0.0)
                .sum();

        DashboardStats stats = new DashboardStats(
                totalHotels,
                totalRooms,
                totalCustomers,
                totalBookings,
                pendingBookings,
                confirmedBookings,
                revenue
        );

        return ResponseEntity.ok(stats);
    }
}