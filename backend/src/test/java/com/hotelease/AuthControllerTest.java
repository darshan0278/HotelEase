package com.hotelease;

import com.hotelease.dto.request.LoginRequest;
import com.hotelease.dto.request.RegisterRequest;
import com.hotelease.dto.response.AuthResponse;
import com.hotelease.dto.response.UserInfo;
import com.hotelease.entity.Role;
import com.hotelease.entity.User;
import com.hotelease.repository.UserRepository;
import com.hotelease.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    void register_Success() throws Exception {
        RegisterRequest request = RegisterRequest.builder()
                .email("test@example.com")
                .password("password123")
                .fullName("Test User")
                .phone("+1234567890")
                .build();

        MvcResult result = mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "test@example.com",
                                    "password": "password123",
                                    "fullName": "Test User",
                                    "phone": "+1234567890"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.refreshToken").exists())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").exists())
                .andExpect(jsonPath("$.user.email").value("test@example.com"))
                .andExpect(jsonPath("$.user.fullName").value("Test User"))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andReturn();

        // Verify user saved in database
        var user = userRepository.findByEmail("test@example.com");
        assertTrue(user.isPresent());
        assertTrue(passwordEncoder.matches("password123", user.get().getPassword()));
        assertEquals(Role.CUSTOMER, user.get().getRole());
        assertTrue(user.get().getIsActive());
    }

    @Test
    void register_DuplicateEmail_Fails() throws Exception {
        // Create existing user
        User existing = User.builder()
                .email("existing@example.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Existing User")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build();
        userRepository.save(existing);

        // Try to register with same email
        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "existing@example.com",
                                    "password": "password123",
                                    "fullName": "New User"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Email already registered"));
    }

    @Test
    void register_InvalidEmail_Fails() throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "invalid-email",
                                    "password": "password123",
                                    "fullName": "Test User"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_ShortPassword_Fails() throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "test@example.com",
                                    "password": "short",
                                    "fullName": "Test User"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_BlankFields_Fails() throws Exception {
        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "",
                                    "password": "",
                                    "fullName": ""
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_Success() throws Exception {
        // Create user first
        User user = User.builder()
                .email("login@example.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Login User")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build();
        userRepository.save(user);

        // Login
        MvcResult result = mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "login@example.com",
                                    "password": "password123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.refreshToken").exists())
                .andExpect(jsonPath("$.user.email").value("login@example.com"))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andReturn();

        // Verify lastLoginAt updated
        var updated = userRepository.findByEmail("login@example.com");
        assertTrue(updated.isPresent());
        assertNotNull(updated.get().getLastLoginAt());
    }

    @Test
    void login_InvalidPassword_Fails() throws Exception {
        User user = User.builder()
                .email("wrongpass@example.com")
                .password(passwordEncoder.encode("correctpassword"))
                .fullName("Wrong Pass User")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build();
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "wrongpass@example.com",
                                    "password": "wrongpassword"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid email or password"));
    }

    @Test
    void login_NonExistentUser_Fails() throws Exception {
        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "nonexistent@example.com",
                                    "password": "password123"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid email or password"));
    }

    @Test
    void login_InactiveUser_Fails() throws Exception {
        User user = User.builder()
                .email("inactive@example.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Inactive User")
                .role(Role.CUSTOMER)
                .isActive(false)
                .emailVerified(true)
                .build();
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "inactive@example.com",
                                    "password": "password123"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logout_Success() throws Exception {
        User user = User.builder()
                .email("logout@example.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Logout User")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build();
        userRepository.save(user);

        String token = jwtUtil.generateAccessToken(user);

        mockMvc.perform(post("/api/auth/logout").with(csrf())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void me_AuthenticatedUser_ReturnsUserInfo() throws Exception {
        User user = User.builder()
                .email("me@example.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Me User")
                .phone("+1234567890")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build();
        userRepository.save(user);

        String token = jwtUtil.generateAccessToken(user);

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("me@example.com"))
                .andExpect(jsonPath("$.fullName").value("Me User"))
                .andExpect(jsonPath("$.phone").value("+1234567890"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.isActive").value(true));
    }

    @Test
    void me_Unauthenticated_Returns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Not authenticated"));
    }

    @Test
    void passwordHashing_UsesBCrypt() throws Exception {
        RegisterRequest request = RegisterRequest.builder()
                .email("hash@example.com")
                .password("password123")
                .fullName("Hash Test")
                .build();

        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "hash@example.com",
                                    "password": "password123",
                                    "fullName": "Hash Test"
                                }
                                """))
                .andExpect(status().isOk());

        var user = userRepository.findByEmail("hash@example.com");
        assertTrue(user.isPresent());
        String hash = user.get().getPassword();
        // BCrypt hashes start with $2a$, $2b$, or $2y$
        assertTrue(hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$"),
                "Password should be BCrypt hashed");
        assertTrue(passwordEncoder.matches("password123", hash));
    }

    @Test
    void jwt_TokenGenerationAndValidation() throws Exception {
        User user = User.builder()
                .email("jwt@example.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("JWT User")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build();
        userRepository.save(user);

        String accessToken = jwtUtil.generateAccessToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);

        // Validate tokens
        assertTrue(jwtUtil.validateToken(accessToken));
        assertFalse(jwtUtil.validateToken(refreshToken));
        assertTrue(jwtUtil.validateRefreshToken(refreshToken));

        // Extract username
        assertEquals("jwt@example.com", jwtUtil.getUsernameFromToken(accessToken));
        assertEquals("jwt@example.com", jwtUtil.getUsernameFromToken(refreshToken));

        // Check roles
        assertTrue(jwtUtil.getRolesFromToken(accessToken).contains("ROLE_CUSTOMER"));
    }

    @Test
    void jwt_InvalidToken_FailsValidation() {
        String invalidToken = "invalid.token.here";
        assertFalse(jwtUtil.validateToken(invalidToken));
    }

    @Test
    void registration_CannotAssignAdminRole() throws Exception {
        // Try to register with ADMIN role (should be ignored)
        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "adminattempt@example.com",
                                    "password": "password123",
                                    "fullName": "Admin Attempt",
                                    "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"));

        var user = userRepository.findByEmail("adminattempt@example.com");
        assertTrue(user.isPresent());
        assertEquals(Role.CUSTOMER, user.get().getRole());
    }

    @Test
    void customer_CannotAccessAdminEndpoints() throws Exception {
        User user = User.builder()
                .email("customer@example.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Customer User")
                .role(Role.CUSTOMER)
                .isActive(true)
                .emailVerified(true)
                .build();
        userRepository.save(user);

        String token = jwtUtil.generateAccessToken(user);

        // Try to access admin endpoint
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_CanAccessAdminEndpoints() throws Exception {
        User admin = User.builder()
                .email("admin@example.com")
                .password(passwordEncoder.encode("password123"))
                .fullName("Admin User")
                .role(Role.ADMIN)
                .isActive(true)
                .emailVerified(true)
                .build();
        userRepository.save(admin);

        String token = jwtUtil.generateAccessToken(admin);

        // This endpoint doesn't exist but would return 404 not 403 if role check passes
        // We can test authorization by checking that it's not 403
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()); // 404 means auth passed, endpoint doesn't exist
    }

    @Test
    void unauthenticated_CannotAccessProtectedEndpoints() throws Exception {
        mockMvc.perform(get("/api/customer/profile"))
                .andExpect(status().isUnauthorized());
    }
}