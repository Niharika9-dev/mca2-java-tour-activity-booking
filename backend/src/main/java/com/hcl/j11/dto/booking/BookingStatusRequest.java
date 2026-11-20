package com.hcl.j11.dto.booking;

import com.hcl.j11.entity.enums.BookingStatus;
import jakarta.validation.constraints.NotNull;

/** PATCH /api/v1/bookings/{id}/status. */
public record BookingStatusRequest(@NotNull(message = "bookingStatus is required") BookingStatus bookingStatus) {
}
