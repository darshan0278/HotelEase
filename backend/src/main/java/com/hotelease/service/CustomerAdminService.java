package com.hotelease.service;

import com.hotelease.dto.response.BookingResponse;
import com.hotelease.entity.Role;
import com.hotelease.entity.User;
import com.hotelease.exception.ResourceNotFoundException;
import com.hotelease.repository.BookingRepository;
import com.hotelease.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CustomerAdminService {
    private final UserRepository users;
    private final BookingRepository bookings;

    @Transactional(readOnly = true)
    public Page<Customer> list(String search, Pageable pageable) {
        return users.searchByRole(Role.CUSTOMER, search, pageable).map(Customer::from);
    }

    @Transactional(readOnly = true)
    public Page<BookingResponse> bookings(Long id, Pageable pageable) {
        requireCustomer(id);
        return bookings.findByUserId(id, pageable).map(BookingResponse::fromEntity);
    }

    @Transactional
    public Customer setActive(Long id, boolean active) {
        User user = requireCustomer(id);
        user.setIsActive(active);
        return Customer.from(user);
    }

    private User requireCustomer(Long id) {
        return users.findByIdAndRole(id, Role.CUSTOMER)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));
    }

    public record Customer(Long id, String email, String fullName, String phone, Role role,
                           Boolean isActive, Boolean emailVerified, LocalDateTime createdAt) {
        static Customer from(User user) {
            return new Customer(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
                    user.getRole(), user.getIsActive(), user.getEmailVerified(), user.getCreatedAt());
        }
    }
}