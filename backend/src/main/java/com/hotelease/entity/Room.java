package com.hotelease.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.util.*;

@Entity
@Table(name = "rooms", indexes = {
    @Index(name = "idx_rooms_hotel", columnList = "hotel_id"),
    @Index(name = "idx_rooms_type", columnList = "type"),
    @Index(name = "idx_rooms_active", columnList = "is_active"),
    @Index(name = "idx_rooms_price", columnList = "price_per_night")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Room extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private RoomType type;

    @Size(max = 100)
    @Column(name = "name")
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @NotNull
    @DecimalMin("0.0")
    @Column(name = "price_per_night", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerNight;

    @Min(1)
    @Max(10)
    @Column(name = "capacity", nullable = false)
    @Builder.Default
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.TINYINT)
    private Integer capacity = 1;

    @Min(0)
    @Column(name = "quantity", nullable = false)
    @Builder.Default
    private Integer quantity = 1;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "amenities", columnDefinition = "JSON")
    private List<String> amenities;

    @Column(name = "size_sqm", precision = 6, scale = 2)
    private BigDecimal sizeSqm;

    @Size(max = 50)
    @Column(name = "bed_type")
    private String bedType;

    @Size(max = 50)
    @Column(name = "view_type")
    private String viewType;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    public enum RoomType {
        SINGLE, DOUBLE, TWIN, SUITE, DELUXE, FAMILY
    }
}