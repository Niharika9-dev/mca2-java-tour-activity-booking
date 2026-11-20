package com.hcl.j11.dto.activity;

import com.hcl.j11.entity.enums.ApprovalStatus;

import java.time.Instant;

/** Angular `ModerationNote`. */
public record ModerationNoteResponse(Long activityId, ApprovalStatus decision, String reason, Instant decidedAt) {
}
