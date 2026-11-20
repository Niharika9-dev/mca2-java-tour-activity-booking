package com.hcl.j11.dto.operator;

import java.math.BigDecimal;

/** Angular `OperatorKpis`: GET /api/v1/operator/dashboard/kpis. */
public record OperatorKpisResponse(
        long activeTours,
        long pendingTours,
        long upcomingSlots,
        long confirmedTravelers,
        BigDecimal revenueInr) {
}
