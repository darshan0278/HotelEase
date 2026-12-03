# HotelEase Authentication & Authorization Documentation

> These design notes describe the original implementation. See the [current API guide](api-documentation.md) and [roadmap](project-plan.md) for current contracts and verification.

## Overview

This document explains the authentication and authorization system for the HotelEase backend API. The implementation uses **Spring Security 6**, **JWT (JSON Web Tokens)**, **BCrypt password hashing**, and **HttpOnly cookies** for secure token storage.

---

## Architecture

```
┌─────────────────┐     ┌──────────────────┐     ┌─────────────────┐
│   React Frontend│────▶│  Spring Boot API │────▶│   MySQL Database│
│  (localhost:5173)│     │  (localhost:8080) │     │  (hoteleas_db)  │
└─────────────────┘     └──────────────────┘     └─────────────────┘
                              │
                    ┌─────────┴─────────┐
                    ▼                   ▼
            ┌───────────────┐    ┌───────────────┐
            │  JWT Access   │    │  HttpOnly     │
            │  Token (24h)  │    │  Cookie       │
            └───────────────┘    └───────────────┘
```

---

## Registration Flow

### Endpoint: `POST /api/auth/register`

**Request Body:**
```json
{
  "email": "user@example.com",
  "password": "securePassword123",
  "fullName": "John Doe",
  "phone": "+1234567890"
}
```

**Validation Rules:**
- Email: Valid format, unique, max 255 chars
- Password: Min 8 chars, max 100 chars
- Full Name: Required, max 100 chars
- Phone: Optional, max 20 chars

**Process:**
1. Validate request DTO
2. Check if email already exists → `400 Bad Request` if duplicate
3. Hash password with **BCrypt (cost factor 12)**
4. Create User with `role = CUSTOMER` (hardcoded, never from request)
5. Save to database
6. Generate JWT access token (24h) + refresh token (7d)
7. Set HttpOnly cookie with access token
8. Return tokens + user info in response

**Response (200 OK):**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIs...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIs...",
  "tokenType": "Bearer",
  "expiresIn": 86400,
  "user": {
    "id": 1,
    "email": "user@example.com",
    "fullName": "John Doe",
    "phone": "+1234567890",
    "role": "CUSTOMER",
    "isActive": true,
    "emailVerified": false
  }
}
```

**Security Note:** The response includes tokens in the body for React to access, but the **HttpOnly cookie** is the primary mechanism. React should use `credentials: 'include'` for subsequent requests.

---

## Login Flow

### Endpoint: `POST /api/auth/login`

**Request Body:**
```json
{
  "email": "user@example.com",
  "password": "securePassword123"
}
```

**Process:**
1. Validate request DTO
2. Use `AuthenticationManager` to authenticate with Spring Security
3. On success: Load `UserDetails`, update `lastLoginAt`
4. Generate new JWT access token + refresh token
5. Set HttpOnly cookie
6. Return tokens + user info

**Response (200 OK):** Same as registration response

**Error Responses:**
- `401 Unauthorized`: Invalid email or password (generic message)
- `401 Unauthorized`: Account inactive
- Generic error message prevents user enumeration

---

## JWT Authentication

### Token Structure

**Access Token (24 hours):**
- Subject: User email
- Issuer: `hotelease`
- Claims: `roles` (e.g., `["ROLE_CUSTOMER"]`)
- Algorithm: HS256
- Signed with secret from environment variable

**Refresh Token (7 days):**
- Same structure, longer expiry
- Used to obtain new access token (future implementation)

### Token Generation

```java
// In JwtUtil
String accessToken = jwtUtil.generateAccessToken(userDetails);
String refreshToken = jwtUtil.generateRefreshToken(userDetails);
```

### Token Validation

```java
// In JwtAuthenticationFilter (runs on every request)
String jwt = parseJwt(request);  // From Authorization header or HttpOnly cookie
if (jwt != null && jwtUtil.validateToken(jwt)) {
    String username = jwtUtil.getUsernameFromToken(jwt);
    UserDetails userDetails = userDetailsService.loadUserByUsername(username);
    Authentication auth = jwtUtil.getAuthentication(jwt, userDetails);
    SecurityContextHolder.getContext().setAuthentication(auth);
}
```

### HttpOnly Cookie Approach

**Why HttpOnly Cookies?**
| Approach | Pros | Cons |
|----------|------|------|
| **HttpOnly Cookie** | XSS-safe, automatic sending, CSRF protected with SameSite | Requires CORS credentials, slightly complex |
| localStorage | Simple API | Vulnerable to XSS |
| Authorization Header | Explicit | Manual token management |

**Cookie Configuration:**
```yaml
# Development (application.yml)
cookie:
  secure: false           # HTTP allowed in dev
  same-site: Lax         # CSRF protection, allows top-level navigation
  http-only: true        # JavaScript cannot access

# Production (environment variables)
cookie:
  secure: true           # Requires HTTPS
  same-site: None        # Cross-origin with credentials
  http-only: true
```

**React Frontend Usage:**
```javascript
// Axios instance with credentials
const api = axios.create({
  baseURL: 'http://localhost:8080/api',
  withCredentials: true  // Critical: sends HttpOnly cookie
});

// Login
await api.post('/auth/login', { email, password });

// Subsequent requests automatically include cookie
const user = await api.get('/auth/me');
```

### CSRF Protection

- **SameSite=Lax** (dev) / **SameSite=None + Secure** (prod) provides CSRF protection
- CSRF disabled in Spring Security config since we use stateless JWT + SameSite cookies
- `credentials: 'include'` required on frontend

---

## BCrypt Password Hashing

**Configuration:**
```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);  // Cost factor 12
}
```

**Why Cost Factor 12?**
- 2024+ recommendation for BCrypt
- ~100-300ms per hash on modern hardware
- Balances security vs performance
- Significantly slows brute-force attacks

**Hash Format:** `$2a$12$...` or `$2b$12$...` (automatically generated)

---

## Role-Based Access Control

### Roles

| Role | Description | Spring Security Authority |
|------|-------------|---------------------------|
| **CUSTOMER** | Regular user, books rooms | `ROLE_CUSTOMER` |
| **ADMIN** | System administrator | `ROLE_ADMIN` |

### Authorization Rules

```java
// In SecurityConfig
.authorizeHttpRequests(auth -> auth
    .requestMatchers("/api/auth/**").permitAll()
    .requestMatchers("/api/public/**").permitAll()
    .requestMatchers("/actuator/health").permitAll()
    .requestMatchers("/api/admin/**").hasRole("ADMIN")
    .requestMatchers("/api/customer/**").hasRole("CUSTOMER")
    .anyRequest().authenticated()
)
```

### Method-Level Security

```java
@EnableMethodSecurity(prePostEnabled = true)

// Usage in services/controllers
@PreAuthorize("hasRole('ADMIN')")
@PreAuthorize("hasRole('CUSTOMER')")
@PreAuthorize("@bookingSecurity.isOwner(#bookingId, authentication)")
```

### Role Assignment

- **Public Registration**: Always assigns `CUSTOMER` role (hardcoded in AuthController)
- **Admin Creation**: Only via `AdminBootstrap` using environment variables
- **Never** accept role from public registration request

---

## Admin Bootstrap

### Controlled Admin Creation

Creates initial admin user on application startup using environment variables:

```yaml
# Environment variables (never hardcoded)
ADMIN_EMAIL=admin@hotelease.com
ADMIN_PASSWORD=secureAdminPassword123
ADMIN_FULL_NAME=System Administrator
```

**Implementation:** `AdminBootstrap` implements `CommandLineRunner`:
1. Checks if `admin.email` and `admin.password` are set
2. Checks if admin already exists (idempotent)
3. Creates admin with BCrypt-hashed password
4. Sets `emailVerified=true`, `isActive=true`, `role=ADMIN`

**Security:**
- Runs only in non-test profiles (`@Profile("!test")`)
- No default password - must be provided via env vars
- Logs creation (no password in logs)

---

## Security Configuration Summary

### Spring Security Filter Chain
```java
http
    .csrf(AbstractHttpConfigurer::disable())  // Stateless JWT + SameSite cookies
    .cors(cors -> cors.configurationSource(corsConfig()))
    .sessionManagement(SessionCreationPolicy.STATELESS)
    .authorizeHttpRequests(...)  // Rules above
    .authenticationProvider(daoAuthProvider())  // BCrypt + UserDetailsService
    .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
    .exceptionHandling(...)  // Custom 401/403 responses
```

### CORS Configuration
```java
@Bean
public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(List.of("http://localhost:5173", "http://localhost:3000"));
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(List.of("*"));
    config.setAllowCredentials(true);  // Required for HttpOnly cookies
    config.setMaxAge(3600L);
    // ...
}
```

### Error Handling
- `401 Unauthorized`: Missing/invalid token, invalid credentials
- `403 Forbidden`: Authenticated but insufficient role
- Generic messages prevent information leakage

---

## API Endpoints

### Public Authentication Endpoints

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| POST | `/api/auth/register` | Register new customer | No |
| POST | `/api/auth/login` | Login with email/password | No |
| POST | `/api/auth/logout` | Clear auth cookie | Yes (cookie) |
| GET | `/api/auth/me` | Get current user info | Yes (token/cookie) |

### Protected Endpoints (Future)

| Method | Endpoint | Role Required |
|--------|----------|---------------|
| GET | `/api/customer/bookings` | CUSTOMER |
| GET | `/api/customer/profile` | CUSTOMER |
| GET | `/api/admin/users` | ADMIN |
| GET | `/api/admin/hotels` | ADMIN |

---

## Environment Variables

### Required for Production

```bash
# Database
DB_URL=jdbc:mysql://localhost:3306/hoteleas_db?createDatabaseIfNotExist=true&useSSL=false
DB_USERNAME=your_db_user
DB_PASSWORD=your_secure_db_password

# JWT (MINIMUM 32 CHARACTERS)
JWT_SECRET=your-super-secret-random-key-at-least-32-characters-long

# Admin Bootstrap (optional)
ADMIN_EMAIL=admin@yourdomain.com
ADMIN_PASSWORD=your-secure-admin-password
ADMIN_FULL_NAME=System Administrator

# Cookie (production)
COOKIE_SECURE=true
COOKIE_SAME_SITE=None
```

### Development Defaults (application.yml)

```yaml
# These have defaults but can be overridden
DB_URL=jdbc:mysql://localhost:3306/hoteleas_db...
DB_USERNAME=root
DB_PASSWORD=
JWT_SECRET=your-super-secret-key-min-32-chars-for-hs256
COOKIE_SECURE=false
COOKIE_SAME_SITE=Lax
```

**Never commit `.env` files or real secrets to Git!** Use `.env.example` as template.

---

## Testing

### Run Tests
```bash
cd backend
mvn test
```

### Test Coverage
| Test Class | Scenarios |
|------------|-----------|
| `AuthControllerTest` | Registration (success, duplicate, validation), Login (success, invalid password, non-existent, inactive), Logout, /me (authenticated, unauthenticated), Password hashing (BCrypt), JWT (generation, validation, expiration), Role enforcement (customer cannot access admin, admin can access admin, unauthenticated blocked), Admin role cannot be assigned via registration |

### Key Test Assertions
- ✅ Registration creates user with BCrypt hash
- ✅ Duplicate email returns 400
- ✅ Invalid email/password returns 401 with generic message
- ✅ Inactive user cannot login
- ✅ JWT tokens valid for correct user
- ✅ Invalid tokens rejected
- ✅ Public registration always assigns CUSTOMER
- ✅ Customer gets 403 for /api/admin/**
- ✅ Admin gets 404 (not 403) for /api/admin/** (auth passes)
- ✅ Unauthenticated gets 401 for protected endpoints

---

## Security Checklist

- [x] BCrypt with cost factor 12
- [x] JWT HS256 with environment variable secret
- [x] Access token 24h, refresh token 7d
- [x] HttpOnly cookies with SameSite
- [x] CORS restricted to frontend origin
- [x] Credentials allowed for cookie auth
- [x] Role-based authorization (CUSTOMER, ADMIN)
- [x] Method-level security enabled
- [x] Admin bootstrap via env vars (no hardcoded defaults)
- [x] Public registration forces CUSTOMER role
- [x] Generic error messages (no user enumeration)
- [x] Password never returned in responses
- [x] DTOs used for requests/responses
- [x] CSRF protected via SameSite cookies

---

## Next Steps (Stage 5+)

- Refresh token endpoint (`POST /api/auth/refresh`)
- Email verification flow
- Password reset flow
- OAuth2 / Social login
- Audit logging for auth events
- Rate limiting on auth endpoints