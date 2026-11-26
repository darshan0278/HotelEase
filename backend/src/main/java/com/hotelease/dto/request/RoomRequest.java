package com.hotelease.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomRequest {

    @NotBlank(message = "Room type is required")
    private String type;

    @Size(max = 100, message = "Room name must not exceed 100 characters")
    private String name;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    @NotNull(message = "Price per night is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Price must be positive or zero")
    private BigDecimal pricePerNight;

    @Min(value = 1, message = "Capacity must be at least 1")
    @Max(value = 10, message = "Capacity must not exceed 10")
    private Integer capacity = 1;

    @Min(value = 0, message = "Quantity cannot be negative")
    private Integer quantity = 1;

    private List<String> amenities;

    private String sizeSqm;

    @Size(max = 50, message = "Bed type must not exceed 50 characters")
    private String bedType;

    @Size(max = 50, message = "View type must not exceed 50 characters")
    private String viewType;
}