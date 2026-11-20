package com.hcl.j11.dto.admin;

import jakarta.validation.constraints.NotNull;

/** PATCH /api/v1/admin/operators/{id}/verify: { verified }. */
public record VerifyOperatorRequest(@NotNull(message = "verified is required") Boolean verified) {
}
