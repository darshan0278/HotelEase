# HotelEase Booking & Payment API Documentation

> These design notes describe the original implementation. See the [current API guide](api-documentation.md) and [roadmap](project-plan.md) for current contracts and verification.

## Overview

This document describes the booking and payment system for HotelEase. The system handles room availability checking, booking creation with double-booking prevention, booking status management, test-mode payments, and cancellation policies.

---

## Booking Workflow

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   SEARCH    │────▶│  AVAILABLE  │────▶│   CREATE    │────▶│   PAYMENT   │
│  AVAILABLE  │     │   ROOMS     │     │   BOOKING   │     │   (TEST)    │
└─────────────┘     └─────────────┘     └─────────────┘     └─────────────┘
                           │                    │                    │
                           ▼                    ▼                    ▼
                    Check dates,           Create PENDING        Process test
                    room status,           booking with           payment,
                    overlapping            calculated price       update status
                    bookings
```

---

## Date Overlap Calculation

A room is **unavailable** if there exists any booking with:
- Status: `PENDING` (within hold period), `CONFIRMED`, or `CHECKED_IN`
- Date overlap: `existing.checkIn < requested.checkOut AND existing.checkOut > requested.checkIn`

```java
// Date overlap logic
boolean overlaps = existingCheckIn.isBefore(requestedCheckOut) &&
                   existingCheckOut.isAfter(requestedCheckIn);
```

### Examples

| Existing Booking | New Request | Overlaps? |
|-----------------|-------------|-----------|
| 5 Jan - 10 Jan  | 8 Jan - 12 Jan | ✅ Yes |
| 5 Jan - 10 Jan  | 10 Jan - 15 Jan | ❌ No (adjacent) |
| 5 Jan - 10 Jan  | 12 Jan - 15 Jan | ❌ No |
| 5 Jan - 10 Jan  | 3 Jan - 6 Jan   | ✅ Yes |

---

## Booking Hold/Expiration Policy

### PENDING Booking Hold Period: 24 Hours

When a booking is created:
- Status = `PENDING`
- Room is **blocked** for other bookings
- Customer has **24 hours** to complete payment
- After 24 hours: booking **automatically expires** and room becomes available again

### Implementation
```java
private static final int PENDING_HOLD_HOURS = 24;

// In availability check:
if (booking.getStatus() == BookingStatus.PENDING) {
    LocalDateTime holdExpiry = booking.getCreatedAt().plusHours(PENDING_HOLD_HOURS);
    if (LocalDateTime.now().isAfter(holdExpiry)) {
        // Expired - room is available
        continue;
    }
    // Still within hold - room blocked
}
```

---

## Double-Booking Prevention

### Strategy: Database-Level Optimistic Locking + Pessimistic Check

1. **Availability Check** (before transaction): Query for conflicting bookings
2. **Transaction with Locking** (READ_COMMITTED isolation):
   - Re-check availability inside transaction
   - Save booking with `@Version` optimistic lock
   - If conflict detected: throws `OptimisticLockException`

### Why This Approach?

| Strategy | Pros | Cons |
|----------|------|------|
| **Optimistic Locking (@Version)** | No deadlocks, good for low contention | Retry needed on conflict |
| **Pessimistic Locking (SELECT FOR UPDATE)** | Strong consistency | Can cause deadlocks |
| **Our Hybrid** | Balance of safety and performance | Slight complexity |

### Test: Simultaneous Booking Attempts

```java
// Simulates two users trying to book same room simultaneously
@Test
void concurrentBookingAttempts_OnlyOneSucceeds() {
    // Both users check availability - both see "available"
    // Both submit booking simultaneously
    // Database transaction ensures only ONE succeeds
    // Second attempt throws BookingConflictException
}
```

---

## Booking Status Transitions

```
PENDING ──▶ CONFIRMED ──▶ CHECKED_IN ──▶ CHECKED_OUT ──▶ COMPLETED
   │           │             │
   │           │             └──────────────▶ CANCELLED
   │           │
   │           └───────────────────────────▶ CANCELLED
   │
   └───────────────────────────────────────▶ EXPIRED (auto after 24h)
```

### Status Definitions

| Status | Description | Who Can Set |
|--------|-------------|-------------|
| `PENDING` | Created, awaiting payment | System (auto) |
| `CONFIRMED` | Payment received | Customer (via payment) / Admin |
| `CHECKED_IN` | Guest checked in | Admin/Staff |
| `CHECKED_OUT` | Guest checked out | Admin/Staff |
| `COMPLETED` | Stay finished | System (auto) |
| `CANCELLED` | Cancelled by user/admin | Customer / Admin |
| `REJECTED` | Rejected by admin | Admin |

### Transition Rules

| From | To | Allowed By | Conditions |
|------|----|------------|------------|
| PENDING | CONFIRMED | Payment success / Admin | Payment successful |
| PENDING | CANCELLED | Customer / Admin | >24h before check-in |
| PENDING | EXPIRED | System (auto) | 24h hold expired |
| CONFIRMED | CHECKED_IN | Admin | Guest arrives |
| CONFIRMED | CANCELLED | Customer / Admin | >24h before check-in |
| CHECKED_IN | CHECKED_OUT | Admin | Guest departs |
| CHECKED_OUT | COMPLETED | System (auto) | Stay finished |
| Any | REJECTED | Admin | Any time |

---

## Test-Mode Payment Simulation

### Payment Methods (Test Only)
| Method | Description | Success Rate |
|--------|-------------|--------------|
| `TEST_CARD` | Simulated card | Configurable |
| `TEST_UPI` | Simulated UPI | 80% |
| `TEST_NETBANKING` | Simulated net banking | Configurable |
| `TEST_WALLET` | Simulated wallet | 100% |

### Test Card Numbers
| Card Number | Result |
|-------------|--------|
| `4111 1111 1111 1111` | ✅ Always succeeds |
| `4242 4242 4242 4242` | ❌ Always fails |
| `4333 3333 3333 3333` | 🎲 Random (50/50) |

### Payment Flow

```
1. Customer creates booking (PENDING)
2. Customer initiates payment → POST /api/bookings/{id}/payments
3. System creates payment record (PENDING)
4. Customer submits test card → POST /api/bookings/{id}/payments/process
4. System simulates payment based on card number
5. SUCCESS → Booking = CONFIRMED, Payment = SUCCESS
5. FAILED → Booking stays PENDING, Payment = FAILED
```

---

## Cancellation & Refund Rules

### Cancellation Policy
| Time Before Check-in | Refund | Booking Status |
|---------------------|--------|----------------|
| > 24 hours | Full refund | CANCELLED |
| ≤ 24 hours | No refund | Not allowed |

### Refund Process
- Only `SUCCESS` payments can be refunded
- Refund sets payment status to `REFUNDED`
- Booking status set to `CANCELLED`
- No actual money movement (test mode)

---

## API Endpoints

### Availability
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| GET | `/api/hotels/{hotelId}/rooms/{roomId}/availability` | Public | Check room availability |

**Query Parameters:**
| Param | Required | Type | Description |
|-------|----------|------|-------------|
| checkIn | Yes | date | Check-in date (YYYY-MM-DD) |
| checkOut | Yes | date | Check-out date (YYYY-MM-DD) |

**Response (Available):**
```json
{
  "hotelId": 1,
  "roomId": 5,
  "roomName": "Deluxe Suite",
  "roomType": "DELUXE",
  "checkIn": "2025-01-15",
  "checkOut": "2025-01-18",
  "available": true,
  "reason": null
}
```

**Response (Unavailable):**
```json
{
  "hotelId": 1,
  "roomId": 5,
  "available": false,
  "reason": "Room is already booked for selected dates"
}
```

---

### Bookings (Customer)

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/bookings` | CUSTOMER | Create booking |
| GET | `/api/bookings/my` | CUSTOMER | List my bookings (paginated) |
| GET | `/api/bookings/{bookingId}` | CUSTOMER | Get my booking by ID |
| PUT | `/api/bookings/{bookingId}/cancel` | CUSTOMER | Cancel my booking |

#### Create Booking
```json
POST /api/bookings
Content-Type: application/json
Authorization: Bearer <token>

{
  "roomId": 5,
  "checkIn": "2025-01-15",
  "checkOut": "2025-01-18",
  "guests": 2,
  "specialRequests": "Late check-in"
}
```

**Response (201 Created):**
```json
{
  "id": 10,
  "bookingReference": "HTL-20250115-ABC123",
  "userId": 3,
  "userEmail": "customer@example.com",
  "roomId": 5,
  "hotelId": 1,
  "hotelName": "Grand Palace",
  "checkIn": "2025-01-15",
  "checkOut": "2025-01-18",
  "guests": 2,
  "totalNights": 3,
  "pricePerNight": 15000.00,
  "totalPrice": 45000.00,
  "status": "PENDING",
  "specialRequests": "Late check-in",
  "createdAt": "2025-01-15T10:30:00"
}
```

#### Cancel Booking
```json
PUT /api/bookings/10/cancel?reason=Changed plans
Authorization: Bearer <token>
```

---

### Payments (Customer)

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/bookings/{bookingId}/payments` | CUSTOMER | Create payment record |
| POST | `/api/bookings/{bookingId}/payments/process` | CUSTOMER | Process test payment |
| GET | `/api/bookings/{bookingId}/payments` | CUSTOMER | Get payment details |

#### Create Payment
```json
POST /api/bookings/10/payments
Authorization: Bearer <token>
Content-Type: application/json

{
  "method": "TEST_CARD"
}
```

#### Process Payment
```json
POST /api/bookings/10/payments/process
Authorization: Bearer <token>
Content-Type: application/json

{
  "method": "TEST_CARD",
  "testCardNumber": "4111111111111111",
  "expiryMonth": "12",
  "expiryYear": "25",
  "cvv": "123"
}
```

---

### Bookings (Admin)

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| GET | `/api/admin/bookings` | ADMIN | List all bookings (paginated, filterable) |
| GET | `/api/admin/bookings/{bookingId}` | ADMIN | Get any booking |
| PUT | `/api/admin/bookings/{bookingId}/status` | ADMIN | Update booking status |

#### Update Status
```json
PUT /api/admin/bookings/10/status
Authorization: Bearer <admin_token>
Content-Type: application/json

{
  "status": "CONFIRMED"
}
```

---

## Error Responses

| Code | Error | Example Message |
|------|-------|-----------------|
| 400 | Validation Failed | "Check-out date must be after check-in date" |
| 401 | Unauthorized | "Authentication required" |
| 403 | Forbidden | "Access denied" |
| 404 | Not Found | "Booking not found with id: 999" |
| 409 | Conflict | "Room is not available for selected dates" |
| 500 | Internal Error | "An unexpected error occurred" |

---

## Security

| Feature | Implementation |
|---------|----------------|
| Authentication | JWT with HttpOnly cookies |
| Customer Access | Only own bookings (`@PreAuthorize("hasRole('CUSTOMER')")`) |
| Admin Access | All bookings (`@PreAuthorize("hasRole('ADMIN')")`) |
| Public Access | Availability check only |
| Ownership Check | Service verifies `booking.getUser().getId() == currentUserId` |

---

## Concurrency Testing

### Test Scenario: Simultaneous Booking Attempts

```java
@Test
void concurrentBookingAttempts_OnlyOneSucceeds() {
    // Setup: room available for Jan 15-17
    // Thread 1: User A books Jan 15-17
    // Thread 2: User B books Jan 15-17 (same time)
    // Expected: One succeeds, one gets BookingConflictException
}
```

### Implementation Details
- Uses `READ_COMMITTED` isolation level
- Re-checks availability inside transaction
- Optimistic locking with `@Version` on Booking entity
- Proper exception handling for optimistic lock failures

---

## Database Considerations

### Indexes for Performance
```sql
-- Booking queries
INDEX idx_bookings_user (user_id)
INDEX idx_bookings_room (room_id)
INDEX idx_bookings_status (status)
INDEX idx_bookings_dates (check_in, check_out)
INDEX idx_bookings_reference (booking_reference)

-- Payment queries
INDEX idx_payments_booking (booking_id)
INDEX idx_payments_status (status)
```

### No Schema Changes Required
All features work with existing Stage 3 schema.

---

## Postman Testing Guide

### 1. Login as Customer
```bash
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{"email": "customer@test.com", "password": "password123"}
```
Copy `accessToken` from response.

### 2. Check Availability
```bash
GET http://localhost:8080/api/hotels/1/rooms/5/availability?checkIn=2025-01-15&checkOut=2025-01-18
```

### 3. Create Booking
```bash
POST http://localhost:8080/api/bookings
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "roomId": 5,
  "checkIn": "2025-01-15",
  "checkOut": "2025-01-18",
  "guests": 2
}
```

### 4. Process Payment
```bash
POST http://localhost:8080/api/bookings/10/payments
Authorization: Bearer <accessToken>
Content-Type: application/json

{"method": "TEST_CARD"}
```

```bash
POST http://localhost:8080/api/bookings/10/payments/process
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "method": "TEST_CARD",
  "testCardNumber": "4111111111111111"
}
```

### 5. Cancel Booking
```bash
PUT http://localhost:8080/api/bookings/10/cancel?reason=Changed plans
Authorization: Bearer <accessToken>
```

---

## Summary

| Feature | Status |
|---------|--------|
| Availability API | ✅ |
| Booking Creation | ✅ |
| Double-Booking Prevention | ✅ |
| Status Transitions | ✅ |
| Test-Mode Payments | ✅ |
| Cancellation Rules | ✅ |
| Customer/Admin Endpoints | ✅ |
| Security (ownership + roles) | ✅ |
| Concurrent Booking Tests | ✅ |
| Documentation | ✅ |

All Stage 6 requirements implemented. Ready for verification.