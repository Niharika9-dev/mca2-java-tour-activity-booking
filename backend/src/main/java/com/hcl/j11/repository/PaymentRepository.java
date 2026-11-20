package com.hcl.j11.repository;

import com.hcl.j11.entity.Payment;
import com.hcl.j11.entity.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByBooking_BookingIdOrderByCreatedAtDesc(Long bookingId);

    List<Payment> findByBooking_BookingIdAndPaymentStatus(Long bookingId, PaymentStatus status);

    Optional<Payment> findByTransactionRef(String transactionRef);

    boolean existsByTransactionRef(String transactionRef);

    @Query("SELECT COALESCE(SUM(p.amountInr), 0) FROM Payment p WHERE p.paymentStatus = :status")
    BigDecimal sumAmountByStatus(@Param("status") PaymentStatus status);
}
