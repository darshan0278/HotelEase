package com.hotelease.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRequest {

    @NotNull(message = "Payment method is required")
    private PaymentMethod method;

    @NotNull(message = "Choose a simulated result")
    private Outcome outcome;

    public enum Outcome { APPROVED, DECLINED }

    public record Initiation(@NotNull PaymentMethod method) {}

    public enum PaymentMethod {
        TEST_CARD, TEST_UPI, TEST_NETBANKING, TEST_WALLET
    }
}