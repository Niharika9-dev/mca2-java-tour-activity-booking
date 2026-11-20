package com.hcl.j11.dto.admin;

import com.hcl.j11.dto.activity.OperatorProfileResponse;

import java.time.Instant;

/** Operator row in the admin verification list. */
public record OperatorAdminResponse(
        OperatorProfileResponse profile,
        Long userId,
        String ownerName,
        String email,
        String phone,
        boolean accountActive,
        long totalTours,
        long approvedTours,
        long pendingTours,
        Instant joinedAt) {
}
