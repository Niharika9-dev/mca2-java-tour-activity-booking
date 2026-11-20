package com.hcl.j11.dto.activity;

import com.hcl.j11.entity.enums.ActivityCategory;
import com.hcl.j11.entity.enums.ApprovalStatus;

import java.math.BigDecimal;

/** Angular `Activity`. */
public record ActivityResponse(
        Long activityId,
        Long operatorId,
        String title,
        String description,
        String city,
        ActivityCategory category,
        BigDecimal durationHours,
        BigDecimal basePriceInr,
        String meetingPoint,
        ApprovalStatus approvalStatus) {
}
