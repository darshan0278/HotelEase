package com.hotelease.repository;

import com.hotelease.entity.Payment;
import com.hotelease.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.math.BigDecimal;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    @Query("select coalesce(sum(payment.amount), 0) from Payment payment where payment.status = :status")
    BigDecimal totalByStatus(PaymentStatus status);

    Optional<Payment> findByBookingId(Long bookingId);
    Optional<Payment> findByTransactionId(String transactionId);
    List<Payment> findByStatus(PaymentStatus status);
}