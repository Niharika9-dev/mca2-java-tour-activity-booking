package com.hcl.j11.dto.payment;

import com.hcl.j11.entity.enums.BookingStatus;
import com.hcl.j11.entity.enums.PaymentMode;
import com.hcl.j11.entity.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long paymentId,
        Long bookingId,
        String bookingRef,
        PaymentMode paymentMode,
        BigDecimal amountInr,
        PaymentStatus paymentStatus,
        String transactionRef,
        Instant paidAt,
        Instant refundedAt,
        BookingStatus bookingStatus) {
}
