package com.hcl.j11.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** One step of a tour itinerary (row of ACTIVITY_ITINERARY_STEPS). */
@Embeddable
public class ItineraryStep {

    @Column(name = "title", nullable = false, length = 120)
    private String title;

    @Column(name = "detail", nullable = false, length = 300)
    private String detail;

    protected ItineraryStep() {
    }

    public ItineraryStep(String title, String detail) {
        this.title = title;
        this.detail = detail;
    }

    public String getTitle() { return title; }
    public String getDetail() { return detail; }
}
