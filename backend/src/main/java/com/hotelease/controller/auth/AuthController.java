package com.hotelease.controller.auth;

import com.hotelease.dto.request.LoginRequest;
import com.hotelease.dto.request.RegisterRequest;
import com.hotelease.dto.request.RefreshTokenRequest;
import com.hotelease.dto.response.AuthResponse;
import com.hotelease.dto.response.UserInfo;
import com.hotelease.entity.Role;
import com.hotelease.entity.User;
import com.hotelease.repository.UserRepository;
import com.hotelease.security.JwtUtil;
import com.hotelease.util.CookieUtil;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final CookieUtil cookieUtil;

    @GetMapping("/csrf")
    public ResponseEntity<CsrfToken> csrf(CsrfToken token) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(token);
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request, HttpServletResponse response) {
        String email = request.getEmail().trim().toLowerCase();
        log.info("Registration attempt for email: {}", email);

        // Check if email already exists
        if (userRepository.existsByEmail(email)) {
            log.warn("Registration failed: email already exists: {}", email);
            return ResponseEntity
                    .badRequest()
                    .body(new ErrorResponse("Email already registered"));
        }

        // Create new user (always CUSTOMER role for public registration)
        User user = User.builder()
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .phone(request.getPhone())
                .role(Role.CUSTOMER)  // Always CUSTOMER for public registration
                .isActive(true)
                .emailVerified(true)
                .build();

        user = userRepository.save(user);
        log.info("User registered successfully: {}", user.getEmail());

        // Generate tokens
        String accessToken = jwtUtil.generateAccessToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);

        // Build response
        AuthResponse authResponse = AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(jwtUtil.getAccessTokenExpiry() / 1000) // seconds
                .user(mapToUserInfo(user))
                .build();

        // Set HttpOnly cookie for access token
        cookieUtil.addAuthCookie(response, accessToken, jwtUtil.getAccessTokenExpiry() / 1000);

        return ResponseEntity.ok(authResponse);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        String email = request.getEmail().trim().toLowerCase();
        log.info("Login attempt for email: {}", email);

        try {
            // Authenticate user
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.getPassword())
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);
            User user = (User) authentication.getPrincipal();

            // Update last login time
            user.setLastLoginAt(LocalDateTime.now());
            userRepository.save(user);

            log.info("User logged in successfully: {}", user.getEmail());

            // Generate tokens
            String accessToken = jwtUtil.generateAccessToken(user);
            String refreshToken = jwtUtil.generateRefreshToken(user);

            // Build response
            AuthResponse authResponse = AuthResponse.builder()
                    .accessToken(accessToken)
                    .refreshToken(refreshToken)
                    .expiresIn(jwtUtil.getAccessTokenExpiry() / 1000)
                    .user(mapToUserInfo(user))
                    .build();

            // Set HttpOnly cookie
            cookieUtil.addAuthCookie(response, accessToken, jwtUtil.getAccessTokenExpiry() / 1000);

            return ResponseEntity.ok(authResponse);

        } catch (AuthenticationException e) {
            log.warn("Login failed for email: {}", email);
            return ResponseEntity
                    .status(401)
                    .body(new ErrorResponse("Invalid email or password"));
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@Valid @RequestBody RefreshTokenRequest request, HttpServletResponse response) {
        String refreshToken = request.getRefreshToken();

        if (refreshToken == null || !jwtUtil.validateRefreshToken(refreshToken)) {
            return ResponseEntity
                    .status(401)
                    .body(new ErrorResponse("Invalid or expired refresh token"));
        }

        String email = jwtUtil.getUsernameFromToken(refreshToken);
        var userOptional = userRepository.findByEmailAndIsActiveTrue(email);

        if (userOptional.isEmpty() || !userOptional.get().isEnabled()) {
            return ResponseEntity
                    .status(401)
                    .body(new ErrorResponse("User not found or inactive"));
        }

        User user = userOptional.get();

        // Generate new tokens
        String newAccessToken = jwtUtil.generateAccessToken(user);
        String newRefreshToken = jwtUtil.generateRefreshToken(user);

        AuthResponse authResponse = AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .expiresIn(jwtUtil.getAccessTokenExpiry() / 1000)
                .user(mapToUserInfo(user))
                .build();

        cookieUtil.addAuthCookie(response, newAccessToken, jwtUtil.getAccessTokenExpiry() / 1000);

        return ResponseEntity.ok(authResponse);
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletResponse response) {
        // Clear the auth cookie
        cookieUtil.clearAuthCookie(response);
        log.info("User logged out");

        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated() ||
                !(authentication.getPrincipal() instanceof User user)) {
            return ResponseEntity
                    .status(401)
                    .body(new ErrorResponse("Not authenticated"));
        }

        UserInfo userInfo = mapToUserInfo(user);

        return ResponseEntity.ok(userInfo);
    }

    private UserInfo mapToUserInfo(User user) {
        return UserInfo.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .role(user.getRole())
                .isActive(user.getIsActive())
                .emailVerified(user.getEmailVerified())
                .build();
    }

    // Error response record
    private record ErrorResponse(String error) {}
}