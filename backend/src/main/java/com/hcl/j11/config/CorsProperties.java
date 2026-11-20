package com.hcl.j11.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** {@code app.cors.allowed-origins} — comma-separated list, e.g. http://localhost:4200. */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    }
}
