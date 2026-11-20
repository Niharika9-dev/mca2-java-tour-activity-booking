package com.hcl.j11.dto.booking;

/** Angular `ManifestRow`. */
public record ManifestRowResponse(
        BookingResponse booking,
        String travelerName,
        String travelerPhone,
        long messageCount,
        boolean lastMessageFromTraveler) {
}
