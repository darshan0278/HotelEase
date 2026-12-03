# HotelEase REST API

Development origin `http://127.0.0.1:8080`. Browser requests can use the Vite proxy at `http://127.0.0.1:5173/api`. For a write request, first make a GET request to `/api/auth/csrf`, keep the cookie, and pass the returned token in the returned header name.

| Access | Operations |
| --- | --- |
| Public | `GET /actuator/health`, `GET /api/hotels`, `GET /api/hotels/search?q=Mumbai`, `GET /api/hotels/{hotelId}` |
| Public | `GET /api/hotels/{hotelId}/rooms` accepts `guests`, `type`, `minPrice`, and `maxPrice`. Room details and availability are under `/api/hotels/{hotelId}/rooms/{roomId}`. Availability accepts ISO `checkIn` and `checkOut` dates. |
| Public | `GET /api/hotels/{hotelId}/reviews` and `GET /api/hotels/{hotelId}/reviews/rating` expose approved reviews and the average rating. |
| Authentication | `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `POST /api/auth/refresh`, and `GET /api/auth/me`. Registration creates a customer. Bootstrap the first admin with backend environment variables. |
| Customer | `POST /api/bookings` accepts `roomId`, `checkIn`, `checkOut`, and `guests`. Read `/api/bookings/my` and `/api/bookings/{id}`. Cancel with `PUT /api/bookings/{id}/cancel`. |
| Customer | Initiate at `POST /api/bookings/{id}/payments` with `{"method":"TEST_CARD"}`. Process at `POST /api/bookings/{id}/payments/process` with `{"method":"TEST_CARD","outcome":"APPROVED"}`. Use `DECLINED` to exercise the failure path. Read status with `GET /api/bookings/{id}/payments`. |
| Customer | Submit a review to `POST /api/hotels/{hotelId}/reviews` after an eligible stay. Update or delete an owned review at `/api/hotels/{hotelId}/reviews/{reviewId}`. |
| Admin | Get totals from `GET /api/admin/dashboard`. List and create hotels at `/api/admin/hotels`. Update or deactivate with the hotel ID. |
| Admin | List or create rooms at `/api/admin/rooms/{hotelId}`. Update or deactivate at `/api/admin/rooms/{roomId}`. |
| Admin | List bookings at `/api/admin/bookings`. Update with `PUT /api/admin/bookings/{bookingId}/status`. |
| Admin | List customers at `/api/admin/customers?search=example`. Read customer bookings at `/api/admin/customers/{id}/bookings`. Change account status using `PATCH /api/admin/customers/{id}` and `{"active":false}`. |
| Admin | List reviews at `/api/admin/reviews`. Approve and reject at `/api/admin/reviews/{id}/approve` and `/api/admin/reviews/{id}/reject` with PUT. |

Pagination uses zero-based `page` and `size` parameters. Check authentication, role, and ownership separately when verifying access. Typical responses include `400` for invalid input, `401` for missing authentication, `403` for access denial, `404` for missing records, and `409` for booking conflicts.

Import the [Postman collection](hotelease.postman_collection.json) for a runnable local workflow.