package com.hotelease.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DashboardStats {
    private long totalHotels;
    private long totalRooms;
    private long totalCustomers;
    private long totalBookings;
    private long pendingBookings;
    private long confirmedBookings;
    private java.math.BigDecimal revenue;
}
