package com.hcl.j11.dto.activity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Angular `ItineraryStep`: { title, detail }. */
public record ItineraryStepDto(
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 300) String detail) {
}
