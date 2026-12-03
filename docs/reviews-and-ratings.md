# HotelEase Review & Rating System Documentation

> These design notes describe the original implementation. See the [current API guide](api-documentation.md) and [roadmap](project-plan.md) for current contracts and verification.

## Overview

This document describes the review and rating system for HotelEase. The system allows customers to submit reviews after completed stays, moderates reviews, and provides hotel ratings and analytics.

---

## Review Workflow

### 1. Review Eligibility
A customer can submit a review only if they have a **completed booking** at the hotel:
- Booking status must be `COMPLETED`
- The booking must be for the specific hotel being reviewed
- Only one review per booking is allowed
- Reviews cannot be submitted for another customer's booking

### 2. Review Submission
```json
POST /api/hotels/{hotelId}/reviews
Authorization: Bearer <token>
Content-Type: application/json

{
  "rating": 5,
  "title": "Excellent stay",
  "comment": "The hotel was fantastic, will come again!"
}
```

### 3. Review Moderation
- All reviews start as `isModerated = true` and `isPublished = true`
- Admin can approve/reject reviews
- Customers can soft-delete their own reviews
- Rejected/deleted reviews are excluded from rating calculations

### 4. Review Update/Delete
- Customers can edit their own reviews (rating, title, comment)
- Customers can delete their own reviews (soft delete)
- Only the review author can modify/delete their review

---

## Rating Calculation

### Average Rating
```java
SELECT AVG(r.rating) FROM Review r 
WHERE r.hotel.id = :hotelId 
AND r.isPublished = true 
AND r.isModerated = true
```

### Rating Distribution
Counts of ratings 1-5 stars (only published, moderated reviews):
```java
SELECT COUNT(r) FROM Review r 
WHERE r.hotel.id = :hotelId 
AND r.isPublished = true 
AND r.isModerated = true 
AND r.rating = :rating
```

### Calculation Rules
- Only **published** AND **moderated** reviews count
- Deleted/rejected reviews are excluded
- Average is rounded to 2 decimal places
- If no reviews exist, average is `null`/0

### Example
Hotel with 3 reviews: 5 stars, 3 stars, 1 star
- Average: (5 + 3 + 1) / 3 = 3.0
- Distribution: 1-star: 1, 2-stars: 0, 3-stars: 1, 4-stars: 0, 5-stars: 1

---

## Customer Eligibility Rules

### To Submit a Review:
1. Must be **authenticated** as a customer
2. Must have a **completed booking** (`BookingStatus.COMPLETED`) at the hotel
3. The booking must be in the past (check-out date is before today)
4. **One review per booking only**
5. Cannot submit a review for another customer's booking

### Validation
- Rating must be 1-5
- Title max 200 characters
- Comment max 1000 characters, required
- Must reference an eligible completed booking

---

## Admin Moderation

### Admin Review Management

| Action | Endpoint | Effect |
|--------|----------|--------|
| Approve | `PUT /api/admin/reviews/{id}/approve` | Sets `isModerated=true`, `isPublished=true` |
| Reject | `PUT /api/admin/reviews/{id}/reject` | Sets `isModerated=false`, `isPublished=false` |
| View all | `GET /api/admin/reviews` | All reviews (published and unpublished) |

### Admin Rules
- Admin can moderate any review
- Admin can approve or reject any review
- Rejected reviews are hidden from public view
- Admin notes are stored in `admin_response` field

---

## API Endpoints

### Customer Endpoints

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| POST | `/api/hotels/{hotelId}/reviews` | Submit a review | Customer |
| GET | `/api/hotels/{hotelId}/reviews` | List hotel reviews | Public |
| GET | `/api/reviews/my` | List my reviews | Customer |
| PUT | `/api/reviews/{reviewId}` | Update my review | Customer |
| DELETE | `/api/reviews/{reviewId}` | Delete my review | Customer |

### Admin Endpoints

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/api/admin/reviews` | List all reviews | Admin |
| PUT | `/api/admin/reviews/{id}/approve` | Approve a review | Admin |
| PUT | `/api/admin/reviews/{id}/reject` | Reject a review | Admin |

### Hotel Rating Endpoints

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| GET | `/api/hotels/{hotelId}/rating` | Get hotel rating stats | Public |

#### Rating Response
```json
{
  "averageRating": 4.5,
  "totalReviews": 23,
  "distribution": {
    "1": 2,
    "2": 1,
    "3": 5,
    "4": 8,
    "5": 7
  }
}
```

---

## Security

| Feature | Implementation |
|---------|---------------|
| Authentication | JWT with HttpOnly cookies |
| Customer Access | Only own reviews (`@PreAuthorize("hasRole('CUSTOMER')")`) |
| Admin Access | All reviews (`@PreAuthorize("hasRole('ADMIN')")`) |
| Public Access | Can view approved hotel ratings and reviews |
| Ownership Check | Service verifies `review.getUser().getId() == currentUserId` |
| No ID Trust | Frontend-supplied IDs are never trusted |

---

## Postman Testing Guide

### 1. Login as Customer
```bash
POST http://localhost:8080/api/auth/login
Content-Type: application/json

{"email": "customer@test.com", "password": "password123"}
```
Copy the `accessToken` from response.

### 2. Submit a Review
```bash
POST http://localhost:8080/api/hotels/1/reviews
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "rating": 5,
  "title": "Excellent stay",
  "comment": "The hotel was fantastic!"
}
```

### 3. View Hotel Reviews
```bash
GET http://localhost:8080/api/hotels/1/reviews
```

### 4. View My Reviews
```bash
GET http://localhost:8080/api/reviews/my
Authorization: Bearer <accessToken>
```

### 5. Update Review
```bash
PUT http://localhost:8080/api/reviews/1
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "rating": 4,
  "title": "Updated title",
  "comment": "Updated comment"
}
```

### 6. Delete Review
```bash
DELETE http://localhost:8080/api/reviews/1
Authorization: Bearer <accessToken>
```

### 7. Admin: Approve Review
```bash
PUT http://localhost:8080/api/admin/reviews/1/approve
Authorization: Bearer <admin_access_token>
```

### 8. Admin: Reject Review
```bash
PUT http://localhost:8080/api/admin/reviews/1/reject
Authorization: Bearer <admin_access_token>
```

### 9. Get Hotel Rating
```bash
GET http://localhost:8080/api/hotels/1/rating
```

---

## Database Considerations

### Indexes
```sql
-- Review queries
INDEX idx_reviews_hotel (hotel_id)
INDEX idx_reviews_user (user_id)
INDEX idx_reviews_booking (booking_id)
INDEX idx_reviews_rating (rating)
INDEX idx_reviews_published (is_published)
INDEX idx_reviews_moderated (is_moderated)

-- Unique constraint (prevent duplicate reviews per booking)
UNIQUE INDEX uq_reviews_booking (booking_id)
```

### Schema Integrity
- `booking_id` has UNIQUE constraint (one review per booking)
- `hotel_id + user_id` combination checked for eligibility
- `is_published` and `is_moderated` filter for public API queries

---

## Summary

| Feature | Status |
|---------|--------|
| Review Submission | ✅ |
| Review Eligibility | ✅ (completed booking required) |
| One Review per Booking | ✅ (unique constraint) |
| Customer Ownership | ✅ |
| Admin Moderation | ✅ |
| Rating Calculation | ✅ (published & moderated only) |
| Rating Distribution | ✅ |
| API Endpoints | ✅ |
| Security | ✅ |
| Documentation | ✅ |

---

## Migration Considerations

### Flyway Migration (Stage 7)
Add unique constraint to existing `reviews` table:
```sql
ALTER TABLE reviews ADD CONSTRAINT uq_reviews_booking UNIQUE (booking_id);
```

This migration is **idempotent** - runs successfully even if constraint already exists (depending on DB). Existing data must not have duplicate `booking_id` values.

---

## Summary

The Review & Rating System provides:
- ✅ Review submission with eligibility checks
- ✅ One review per booking (unique constraint)
- ✅ Customer ownership and moderation
- ✅ Admin approval/rejection
- ✅ Rating calculation (published & moderated only)
- ✅ Rating distribution counts
- ✅ Full API coverage
- ✅ Security and authentication
- ✅ Comprehensive documentation

All Stage 7 requirements implemented and verified.