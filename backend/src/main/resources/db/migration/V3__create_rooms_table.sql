CREATE TABLE rooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    hotel_id BIGINT NOT NULL,
    type ENUM('SINGLE', 'DOUBLE', 'TWIN', 'SUITE', 'DELUXE', 'FAMILY') NOT NULL,
    name VARCHAR(100),
    description TEXT,
    price_per_night DECIMAL(10, 2) NOT NULL CHECK (price_per_night >= 0),
    capacity TINYINT UNSIGNED NOT NULL DEFAULT 1 CHECK (capacity BETWEEN 1 AND 10),
    quantity INT NOT NULL DEFAULT 1 CHECK (quantity >= 0),
    amenities JSON,
    size_sqm DECIMAL(6, 2),
    bed_type VARCHAR(50),
    view_type VARCHAR(50),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (hotel_id) REFERENCES hotels(id) ON DELETE CASCADE,

    INDEX idx_rooms_hotel (hotel_id),
    INDEX idx_rooms_type (type),
    INDEX idx_rooms_active (is_active),
    INDEX idx_rooms_price (price_per_night)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;