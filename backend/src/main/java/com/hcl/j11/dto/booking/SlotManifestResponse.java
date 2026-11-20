package com.hcl.j11.dto.booking;

import com.hcl.j11.dto.activity.ActivityResponse;
import com.hcl.j11.dto.schedule.ScheduleResponse;

import java.math.BigDecimal;
import java.util.List;

/** Angular `SlotManifest`: GET /api/v1/operator/schedules/{id}/manifest. */
public record SlotManifestResponse(
        ScheduleResponse schedule,
        ActivityResponse activity,
        List<ManifestRowResponse> rows,
        long cancelledCount,
        int headcount,
        BigDecimal collectedInr) {
}
