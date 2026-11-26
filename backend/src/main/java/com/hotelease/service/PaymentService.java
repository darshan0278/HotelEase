package com.hotelease.service;

import com.hotelease.dto.request.PaymentRequest;
import com.hotelease.dto.response.PaymentResponse;
import com.hotelease.entity.Booking;
import com.hotelease.entity.BookingStatus;
import com.hotelease.entity.Payment;
import com.hotelease.entity.PaymentStatus;
import com.hotelease.exception.ResourceNotFoundException;
import com.hotelease.repository.BookingRepository;
import com.hotelease.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;

    // PENDING booking hold period (must match BookingService)
    private static final int PENDING_HOLD_HOURS = 24;

    // Test card prefixes for simulation
    private static final String[] TEST_CARD_PREFIXES = {
            "41111111", "42424242", "43333333" // Visa/MC test prefixes
    };

    private final SecureRandom random = new SecureRandom();

    @Transactional
    public PaymentResponse createTestPayment(Long bookingId, Payment.PaymentMethod method) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", bookingId));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Cannot create payment for cancelled booking");
        }

        // Check if PENDING booking has expired
        if (booking.getStatus() == BookingStatus.PENDING) {
            LocalDateTime holdExpiry = booking.getCreatedAt().plusHours(PENDING_HOLD_HOURS);
            if (LocalDateTime.now().isAfter(holdExpiry)) {
                throw new IllegalStateException("Booking hold period expired - cannot create payment");
            }
        }

        var existingPayment = paymentRepository.findByBookingId(bookingId);
        if (existingPayment.isPresent()) {
            log.info("Payment already exists for booking {}", bookingId);
            return PaymentResponse.fromEntity(existingPayment.get());
        }

        String transactionId = generateTransactionId();

        Payment payment = Payment.builder()
                .booking(booking)
                .amount(booking.getTotalPrice())
                .currency("INR")
                .method(method)
                .transactionId(transactionId)
                .status(PaymentStatus.PENDING)
                .build();

        payment = paymentRepository.save(payment);
        log.info("Payment initiated for booking {} with transaction ID {}", bookingId, transactionId);

        return PaymentResponse.fromEntity(payment);
    }

    @Transactional
    public PaymentResponse processTestPayment(Long bookingId, PaymentRequest request) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", bookingId));

        // Verify booking status before processing payment
        if (booking.getStatus() == BookingStatus.PENDING) {
            LocalDateTime holdExpiry = booking.getCreatedAt().plusHours(PENDING_HOLD_HOURS);
            if (LocalDateTime.now().isAfter(holdExpiry)) {
                throw new IllegalStateException("Booking hold period expired - cannot process payment");
            }
        } else if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalStateException("Payment can only be processed for PENDING bookings");
        }

        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "bookingId", bookingId));

        if (payment.getStatus() == PaymentStatus.SUCCESS || payment.getStatus() == PaymentStatus.REFUNDED) {
            throw new IllegalStateException("Payment already processed");
        }

        Payment.PaymentMethod method = Payment.PaymentMethod.valueOf(request.getMethod().name());
        boolean success = simulatePayment(request.getTestCardNumber(), method);

        if (success) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setTransactionId(generateTransactionId());
            payment.setPaidAt(LocalDateTime.now());
            payment.setGatewayResponse("{\"approved\": true, \"authCode\": \"TEST001\"}");
            log.info("Payment SUCCESS for booking {} with transaction {}", bookingId, payment.getTransactionId());
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Test card declined");
            payment.setGatewayResponse("{\"approved\": false, \"responseCode\": \"51\"}");
            log.info("Payment FAILED for booking {}", bookingId);
        }

        payment = paymentRepository.save(payment);

        // If payment successful, confirm the booking
        if (success) {
            booking = bookingRepository.findById(bookingId).orElseThrow();
            booking.setStatus(BookingStatus.CONFIRMED);
            bookingRepository.save(booking);
            log.info("Booking {} automatically confirmed after successful payment", bookingId);
        }

        return PaymentResponse.fromEntity(payment);
    }

    @Transactional
    public PaymentResponse refundPayment(Payment payment) {
        if (payment == null) return null;

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            log.warn("Cannot refund payment with status: {}", payment.getStatus());
            return PaymentResponse.fromEntity(payment);
        }

        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRefundedAt(LocalDateTime.now());
        payment.setRefundAmount(payment.getAmount());
        payment = paymentRepository.save(payment);

        log.info("Payment refunded for transaction {}", payment.getTransactionId());
        return PaymentResponse.fromEntity(payment);
    }

    public boolean isPaymentSuccessful(Long bookingId) {
        return paymentRepository.findByBookingId(bookingId)
                .map(p -> p.getStatus() == PaymentStatus.SUCCESS)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByBookingId(Long bookingId) {
        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "bookingId", bookingId));
        return PaymentResponse.fromEntity(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getAllPayments() {
        return paymentRepository.findAll().stream()
                .findFirst()
                .map(PaymentResponse::fromEntity)
                .orElse(null);
    }

    // Test-mode payment simulation
    private boolean simulatePayment(String cardNumber, Payment.PaymentMethod method) {
        if (cardNumber == null || cardNumber.isEmpty()) {
            return false;
        }

        cardNumber = cardNumber.replaceAll("\\s", "");

        // Simulate different outcomes based on card number patterns
        if (cardNumber.startsWith("41111111")) {
            // Always succeeds
            return true;
        } else if (cardNumber.startsWith("42424242")) {
            // Always fails
            return false;
        } else if (cardNumber.startsWith("43333333")) {
            // Random success/failure
            return random.nextBoolean();
        } else {
            // Default: simulate based on method
            switch (method) {
                case TEST_CARD:
                    return true;
                case TEST_UPI:
                    return random.nextDouble() > 0.2; // 80% success
                case TEST_WALLET:
                    return true;
                default:
                    return false;
            }
        }
    }

    private String generateTransactionId() {
        return "TXN-" + System.currentTimeMillis() + "-" + random.nextInt(10000);
    }
}