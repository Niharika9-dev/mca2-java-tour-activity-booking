package com.hcl.j11.dto.admin;

import java.math.BigDecimal;
import java.util.Map;

/** GET /api/v1/admin/metrics. */
public record PlatformMetricsResponse(
        long totalUsers,
        long travelers,
        long operators,
        long verifiedOperators,
        Map<String, Long> activitiesByStatus,
        Map<String, Long> bookingsByStatus,
        long upcomingSlots,
        BigDecimal grossRevenueInr,
        BigDecimal refundedInr) {
}
