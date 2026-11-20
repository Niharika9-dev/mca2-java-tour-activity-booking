package com.hcl.j11.dto.activity;

/** Angular `OperatorTourRow`: GET /api/v1/operator/activities. */
public record OperatorTourRowResponse(
        ActivityResponse activity,
        long upcomingSlots,
        long seatsSold,
        ModerationNoteResponse moderationNote) {
}
