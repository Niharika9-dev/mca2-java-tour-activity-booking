package com.hcl.j11.dto.activity;

/** Angular `ModerationItem`: GET /api/v1/admin/activities. */
public record ModerationItemResponse(
        ActivityResponse activity,
        OperatorProfileResponse operator,
        ModerationNoteResponse note) {
}
