# HotelEase Hotel & Room Management API Documentation

> These design notes describe the original implementation. See the [current API guide](api-documentation.md) and [roadmap](project-plan.md) for current contracts and verification.

## Overview

This document describes the REST API endpoints for managing hotels and rooms in the HotelEase system. The API follows REST conventions and enforces role-based access control.

---

## API Endpoints

### Hotels

| Method | Endpoint | Description | Auth Required | Role |
|--------|----------|-------------|---------------|------|
| POST | `/api/admin/hotels` | Create a new hotel | Yes | ADMIN |
| PUT | `/api/admin/hotels/{id}` | Update a hotel | Yes | ADMIN |
| GET | `/api/hotels` | Get all active hotels (paginated) | No | Public |
| GET | `/api/hotels/{id}` | Get hotel by ID | No | Public |
| GET | `/api/hotels/search` | Search hotels by keyword | No | Public |
| DELETE | `/api/admin/hotels/{id}` | Deactivate hotel (soft delete) | Yes | ADMIN |

### Rooms

| Method | Endpoint | Description | Auth Required | Role |
|--------|----------|-------------|---------------|------|
| POST | `/api/admin/hotels/{hotelId}/rooms` | Add room to hotel | Yes | ADMIN |
| PUT | `/api/admin/hotels/{hotelId}/rooms/{roomId}` | Update room | Yes | ADMIN |
| GET | `/api/hotels/{hotelId}/rooms` | Get all active rooms for hotel | No | Public |
| GET | `/api/hotels/{hotelId}/rooms/{roomId}` | Get room by ID | No | Public |
| DELETE | `/api/admin/hotels/{hotelId}/rooms/{roomId}` | Deactivate room (soft delete) | Yes | ADMIN |

---

## Request/Response Examples

### Create Hotel (POST /api/admin/hotels)

**Request:**
```json
{
  "name": "Grand Palace Hotel",
  "description": "Luxury hotel in the heart of the city",
  "address": "123 Main Street",
  "city": "New Delhi",
  "country": "India",
  "latitude": "28.6139",
  "longitude": "77.2090",
  "starRating": 5,
  "phone": "+91-11-12345678",
  "email": "info@grandpalace.com",
  "website": "https://grandpalace.com",
  "checkInTime": "14:00",
  "checkOutTime": "11:00",
  "cancellationPolicy": "Free cancellation up to 24 hours before check-in"
}
```

**Response (201 Created):**
```json
{
  "id": 1,
  "name": "Grand Palace Hotel",
  "description": "Luxury hotel in the heart of the city",
  "address": "123 Main Street",
  "city": "New Delhi",
  "country": "India",
  "latitude": 28.6139,
  "longitude": 77.2090,
  "starRating": 5,
  "phone": "+91-11-12345678",
  "email": "info@grandpalace.com",
  "website": "https://grandpalace.com",
  "checkInTime": "14:00:00",
  "checkOutTime": "11:00:00",
  "cancellationPolicy": "Free cancellation up to 24 hours before check-in",
  "isActive": true,
  "rooms": []
}
```

### Update Hotel (PUT /api/admin/hotels/{id})

**Request:**
```json
{
  "name": "Grand Palace Hotel & Resort",
  "starRating": 5,
  "phone": "+91-11-87654321"
}
```

**Response (200 OK):**
```json
{
  "id": 1,
  "name": "Grand Palace Hotel & Resort",
  "description": "Luxury hotel in the heart of the city",
  "address": "123 Main Street",
  "city": "New Delhi",
  "country": "India",
  "latitude": 28.6139,
  "longitude": 77.2090,
  "starRating": 5,
  "phone": "+91-11-87654321",
  "email": "info@grandpalace.com",
  "website": "https://grandpalace.com",
  "checkInTime": "14:00:00",
  "checkOutTime": "11:00:00",
  "cancellationPolicy": "Free cancellation up to 24 hours before check-in",
  "isActive": true,
  "rooms": []
}
```

### Get All Hotels (GET /api/hotels)

**Query Parameters:**
| Parameter | Default | Description |
|-----------|---------|-------------|
| page | 0 | Page number (0-indexed) |
| size | 20 | Items per page |
| sort | name,asc | Sort field and direction (e.g., name,desc) |

**Response (200 OK):**
```json
{
  "content": [
    {
      "id": 1,
      "name": "Grand Palace Hotel",
      "city": "New Delhi",
      "starRating": 5,
      "isActive": true,
      "rooms": [...]
    }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 20,
    "sort": { "sorted": true, "unsorted": false }
  },
  "totalElements": 50,
  "totalPages": 3,
  "last": false,
  "first": true,
  "numberOfElements": 20
}
```

### Search Hotels (GET /api/hotels/search)

**Query Parameters:**
| Parameter | Required | Description |
|-----------|----------|-------------|
| q | No | Search keyword (searches name, city, description) |
| page | No | Page number (default 0) |
| size | No | Items per page (default 20) |
| sort | No | Sort field (default name,asc) |

**Example:** `GET /api/hotels/search?q=delhi&page=0&size=10&sort=starRating,desc`

---

### Create Room (POST /api/admin/hotels/{hotelId}/rooms)

**Request:**
```json
{
  "type": "DELUXE",
  "name": "Deluxe King Room",
  "description": "Spacious room with king bed and city view",
  "pricePerNight": 12000.00,
  "capacity": 2,
  "quantity": 10,
  "amenities": ["WiFi", "Air Conditioning", "TV", "Minibar", "Safe"],
  "sizeSqm": "35.5",
  "bedType": "King",
  "viewType": "City"
}
```

**Response (201 Created):**
```json
{
  "id": 1,
  "hotelId": 1,
  "hotelName": "Grand Palace Hotel",
  "type": "DELUXE",
  "name": "Deluxe King Room",
  "description": "Spacious room with king bed and city view",
  "pricePerNight": 12000.00,
  "capacity": 2,
  "quantity": 10,
  "amenities": ["WiFi", "Air Conditioning", "TV", "Minibar", "Safe"],
  "sizeSqm": 35.5,
  "bedType": "King",
  "viewType": "City",
  "isActive": true
}
```

### Get Rooms for Hotel (GET /api/hotels/{hotelId}/rooms)

**Query Parameters:**
| Parameter | Required | Description |
|-----------|----------|-------------|
| page | No | Page number (default 0) |
| size | No | Items per page (default 20) |
| sort | No | Sort field (default type,asc) |
| type | No | Filter by room type (SINGLE, DOUBLE, TWIN, SUITE, DELUXE, FAMILY) |
| minPrice | No | Filter by minimum price per night |
| maxPrice | No | Filter by maximum price per night |

**Examples:**
- `GET /api/hotels/1/rooms?type=DELUXE` - Only DELUXE rooms
- `GET /api/hotels/1/rooms?minPrice=10000&maxPrice=20000` - Rooms $10k-$20k
- `GET /api/hotels/1/rooms?type=SINGLE&minPrice=5000&maxPrice=10000&page=0&size=5` - Combined filters

**Response (200 OK):**
```json
{
  "content": [
    {
      "id": 1,
      "hotelId": 1,
      "hotelName": "Grand Palace Hotel",
      "type": "DELUXE",
      "name": "Deluxe King Room",
      "pricePerNight": 12000.00,
      "capacity": 2,
      "quantity": 10,
      "amenities": ["WiFi", "Air Conditioning"],
      "isActive": true
    }
  ],
  "totalElements": 1,
  "totalPages": 1
}
```

---

## Role Permissions

| Role | Hotel Create | Hotel Update | Hotel Delete | Hotel View | Room Create | Room Update | Room Delete | Room View |
|------|-------------|-------------|-------------|-----------|-------------|-------------|-------------|----------|
| ADMIN | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| CUSTOMER | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ✅ |
| Public | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ✅ |

---

## Validation Rules

### Hotel
| Field | Required | Validation |
|-------|----------|------------|
| name | Yes | Not blank, max 200 chars |
| address | Yes | Not blank, max 500 chars |
| city | Yes | Not blank, max 100 chars |
| country | No | Max 100 chars (default: "India") |
| starRating | No | Integer 1-5 |
| phone | No | Max 20 chars |
| email | No | Valid email format, max 255 chars |
| website | No | Max 255 chars |
| checkInTime | No | HH:mm format (default: 14:00) |
| checkOutTime | No | HH:mm format (default: 11:00) |
| latitude | No | -90 to 90 |
| longitude | No | -180 to 180 |

### Room
| Field | Required | Validation |
|-------|----------|------------|
| type | Yes | Must be one of: SINGLE, DOUBLE, TWIN, SUITE, DELUXE, FAMILY |
| name | No | Max 100 chars |
| pricePerNight | Yes | Non-negative decimal |
| capacity | No | Integer 1-10 (default: 1) |
| quantity | No | Non-negative integer (default: 1) |
| amenities | No | List of strings |
| sizeSqm | No | Positive decimal |
| bedType | No | Max 50 chars |
| viewType | No | Max 50 chars |

### Error Responses

**400 Bad Request (Validation Error):**
```json
{
  "timestamp": "2024-01-15T10:30:00",
  "status": 400,
  "error": "Validation Failed",
  "message": "Invalid input data",
  "path": "/api/admin/hotels",
  "validationErrors": {
    "name": "Hotel name is required",
    "starRating": "Star rating must be between 1 and 5"
  }
}
```

**404 Not Found:**
```json
{
  "error": "Not Found",
  "message": "Hotel not found with id: 999",
  "path": "/api/admin/hotels/999"
}
```

**403 Forbidden:**
```json
{
  "error": "Forbidden",
  "message": "Access denied"
}
```

**401 Unauthorized:**
```json
{
  "error": "Unauthorized",
  "message": "Authentication required"
}
```

---

## Pagination and Search

### Pagination
All list endpoints support Spring Data pagination:

**Request:**
```
GET /api/hotels?page=0&size=10&sort=name,asc
```

**Response includes:**
- `content`: Array of items
- `pageable`: Pagination info (pageNumber, pageSize, sort)
- `totalElements`: Total count
- `totalPages`: Total pages
- `last`: Boolean
- `first`: Boolean

### Search
Hotel search endpoint searches across:
- Hotel name
- City
- Description

**Request:**
```
GET /api/hotels/search?q=delhi palace&page=0&size=10
```

---

## Soft Delete

Both hotels and rooms use **soft delete**:
- `DELETE` endpoint sets `isActive = false`
- Records remain in database for referential integrity
- Public endpoints only return `isActive = true` records
- Admin can still see deactivated records if needed

---

## Testing with Postman

### 1. Get Admin Token
```
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{
  "email": "admin@hotelease.com",
  "password": "your_admin_password"
}
```
Copy the `accessToken` from response.

### 2. Create Hotel
```
POST http://localhost:8080/api/admin/hotels
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "name": "Test Hotel",
  "address": "123 Test St",
  "city": "Test City",
  "starRating": 4
}
```

### 3. List Hotels (Public)
```
GET http://localhost:8080/api/hotels?page=0&size=10
```

### 4. Search Hotels
```
GET http://localhost:8080/api/hotels/search?q=test
```

### 5. Create Room
```
POST http://localhost:8080/api/admin/hotels/1/rooms
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "type": "DELUXE",
  "pricePerNight": 15000,
  "capacity": 2
}
```

### 6. Get Rooms for Hotel
```
GET http://localhost:8080/api/hotels/1/rooms
```

### 7. Deactivate Hotel
```
DELETE http://localhost:8080/api/admin/hotels/1
Authorization: Bearer <accessToken>
```

---

## Implementation Details

### Key Classes

| Class | Purpose |
|-------|---------|
| `HotelService` | Business logic for hotel CRUD, search, pagination |
| `RoomService` | Business logic for room CRUD, hotel-room relationship |
| `HotelAdminController` | Admin-only hotel endpoints (create, update, deactivate) |
| `HotelPublicController` | Public hotel endpoints (list, search, get by ID) |
| `RoomAdminController` | Admin-only room endpoints (create, update, deactivate) |
| `RoomPublicController` | Public room endpoints (list by hotel, get by ID) |
| `HotelRepository` | JPA queries for hotels (search, pagination) |
| `RoomRepository` | JPA queries for rooms (by hotel, filtering) |

### Security Annotations

```java
// Admin controllers
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/api/admin/hotels")

// Method-level security
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<HotelResponse> createHotel(...)

// Public controllers - no annotation needed (permitAll in SecurityConfig)
```

### Pagination Implementation

```java
// Service method
public Page<HotelResponse> getAllActiveHotels(Pageable pageable) {
    return hotelRepository.findByIsActiveTrue(pageable)
            .map(HotelResponse::fromEntity);
}

// Controller
@GetMapping
public ResponseEntity<Page<HotelResponse>> getAllHotels(
        @PageableDefault(size = 20, sort = "name") Pageable pageable) {
    return ResponseEntity.ok(hotelService.getAllActiveHotels(pageable));
}
```

---

## Database Considerations

### Indexes (from migration scripts)
- `idx_hotels_city` - Fast city-based filtering
- `idx_hotels_active` - Filter active hotels
- `idx_hotels_star_rating` - Rating-based sorting
- `idx_rooms_hotel` - Join hotel-rooms
- `idx_rooms_type` - Filter by room type
- `idx_rooms_active` - Filter active rooms
- `idx_rooms_price` - Price range queries
- `idx_hotels_search` - Full-text search on name, city, description

### No Schema Changes Required
All endpoints work with existing Stage 3 database schema. No new migrations needed.

---

## Remaining Issues / Future Improvements

1. **Room filtering by type/price** - Add custom repository method for `filterRoomsByHotel`
2. **Hotel images** - Add image upload endpoints
3. **Availability checking** - Real-time room availability for date ranges
4. **Hotel amenities** - Separate amenities table for hotels
5. **Audit logging** - Track who created/updated/deactivated hotels/rooms

---

## Summary

The Hotel & Room Management API provides:
- ✅ Full CRUD for hotels and rooms (admin only)
- ✅ Public browsing with pagination and search
- ✅ Room filtering by type and price range
- ✅ Role-based security (ADMIN vs CUSTOMER vs Public)
- ✅ Validation and clear error messages
- ✅ Soft delete for data integrity
- ✅ Comprehensive test coverage
- ✅ Postman-ready documentation

---

## Summary

The Hotel & Room Management API provides:
- ✅ Full CRUD for hotels and rooms (admin only)
- ✅ Public browsing with pagination and search
- ✅ Role-based security (ADMIN vs CUSTOMER vs Public)
- ✅ Validation and clear error messages
- ✅ Soft delete for data integrity
- ✅ Comprehensive test coverage
- ✅ Postman-ready documentation