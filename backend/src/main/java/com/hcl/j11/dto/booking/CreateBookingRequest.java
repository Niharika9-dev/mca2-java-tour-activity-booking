package com.hcl.j11.dto.booking;

import com.hcl.j11.entity.enums.PaymentMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Angular `CheckoutRequest` (CreateBookingRequest + paymentMode).
 * With paymentMode the booking is paid and CONFIRMED in the same transaction;
 * without it the booking stays PENDING until POST /api/v1/payments/process.
 */
public record CreateBookingRequest(
        @NotNull(message = "scheduleId is required") Long scheduleId,
        @Min(value = 1, message = "At least 1 participant is required")
        @Max(value = 200, message = "Too many participants") int participantCount,
        @Size(max = 300, message = "Special notes cannot exceed 300 characters") String specialNotes,
        PaymentMode paymentMode) {
}
