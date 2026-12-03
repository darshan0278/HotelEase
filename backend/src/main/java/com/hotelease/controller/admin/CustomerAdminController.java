package com.hotelease.controller.admin;

import com.hotelease.dto.response.BookingResponse;
import com.hotelease.service.CustomerAdminService;
import com.hotelease.service.CustomerAdminService.Customer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/customers")
@RequiredArgsConstructor
public class CustomerAdminController {
    private final CustomerAdminService service;

    @GetMapping
    public Page<Customer> list(@RequestParam(defaultValue = "") String search,
                               @PageableDefault(sort = "id", size = 20) Pageable pageable) {
        return service.list(search.trim(), pageable);
    }

    @GetMapping("/{id}/bookings")
    public Page<BookingResponse> bookings(@PathVariable Long id, Pageable pageable) {
        return service.bookings(id, pageable);
    }

    @PatchMapping("/{id}")
    public Customer update(@PathVariable Long id, @Valid @RequestBody Status request) {
        return service.setActive(id, request.active());
    }

    public record Status(@NotNull Boolean active) {}
}