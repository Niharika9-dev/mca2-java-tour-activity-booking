package com.hcl.j11.dto.message;

import com.hcl.j11.entity.enums.UserRole;

import java.time.Instant;

/** Angular `CoordinationMessage`. */
public record MessageResponse(
        Long messageId,
        Long bookingId,
        String senderName,
        UserRole senderRole,
        String messageText,
        Instant sentAt) {
}
