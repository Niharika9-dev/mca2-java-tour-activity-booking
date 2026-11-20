package com.hcl.j11.dto.activity;

import java.util.List;

/** Angular `TourDetail`: GET /api/v1/activities/{id}. */
public record TourDetailResponse(
        ActivityResponse activity,
        OperatorProfileResponse operator,
        List<ItineraryStepDto> itinerary,
        List<String> inclusions) {
}
