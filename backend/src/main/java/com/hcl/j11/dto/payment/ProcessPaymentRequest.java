package com.hcl.j11.dto.payment;

import com.hcl.j11.entity.enums.PaymentMode;
import jakarta.validation.constraints.NotNull;

/** POST /api/v1/payments/process. */
public record ProcessPaymentRequest(
        @NotNull(message = "bookingId is required") Long bookingId,
        @NotNull(message = "paymentMode is required (UPI, CARD or NETBANKING)") PaymentMode paymentMode) {
}
