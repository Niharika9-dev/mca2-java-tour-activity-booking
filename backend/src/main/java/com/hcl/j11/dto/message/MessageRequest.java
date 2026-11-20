package com.hcl.j11.dto.message;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** POST /api/v1/bookings/{bookingId}/messages: { messageText }. */
public record MessageRequest(
        @NotBlank(message = "Message cannot be empty")
        @Size(max = 500, message = "Message cannot exceed 500 characters") String messageText) {
}
