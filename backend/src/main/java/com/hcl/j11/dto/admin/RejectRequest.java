package com.hcl.j11.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** PATCH /api/v1/admin/activities/{id}/reject: { reason } (Angular requires 15-500 chars). */
public record RejectRequest(
        @NotBlank(message = "A reason is required")
        @Size(min = 15, max = 500, message = "Reason must be 15-500 characters") String reason) {
}
