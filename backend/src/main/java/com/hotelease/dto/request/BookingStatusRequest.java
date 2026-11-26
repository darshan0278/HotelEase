package com.hotelease.dto.request;

import com.hotelease.entity.BookingStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingStatusRequest {

    @NotNull(message = "Status is required")
    private BookingStatus status;
}