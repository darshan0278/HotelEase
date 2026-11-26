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

    @NotBlank(message = "Test card number is required for test payments")
    private String testCardNumber;

    @Pattern(regexp = "\\d{2}", message = "Expiry month must be 2 digits (MM)")
    @Builder.Default
    private String expiryMonth = "12";

    @Pattern(regexp = "\\d{2}", message = "Expiry year must be 2 digits (YY)")
    @Builder.Default
    private String expiryYear = "25";

    @Pattern(regexp = "\\d{3,4}", message = "CVV must be 3 or 4 digits")
    @Builder.Default
    private String cvv = "123";

    public enum PaymentMethod {
        TEST_CARD, TEST_UPI, TEST_NETBANKING, TEST_WALLET
    }
}