package com.hcl.j11.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Swagger UI: http://localhost:8080/swagger-ui.html
 * <ol>
 *   <li>POST /api/v1/auth/login with e.g. traveler@j11.in / password123</li>
 *   <li>Copy {@code jwtToken} into "Authorize" (bearerAuth) — every secured endpoint is then testable.</li>
 * </ol>
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER = "bearerAuth";

    @Bean
    public OpenAPI j11OpenApi(@Value("${server.port:8080}") int port) {
        return new OpenAPI()
                .info(new Info()
                        .title("J11 Tour & Activity Booking Platform API")
                        .version("v1")
                        .description("""
                                REST API for travelers (catalog, booking, payments, coordination messages),
                                tour operators (listings, slots & dynamic INR pricing, manifests) and admins
                                (listing moderation, operator verification, platform metrics).
                                Authenticate via POST /api/v1/auth/login, then click **Authorize** and paste the jwtToken.""")
                        .contact(new Contact().name("J11 Platform Team")))
                .servers(List.of(new Server().url("http://localhost:" + port).description("Local")))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("JWT from POST /api/v1/auth/login (without the 'Bearer ' prefix)")))
                // Applied globally; public endpoints simply ignore the header.
                .addSecurityItem(new SecurityRequirement().addList(BEARER))
                .tags(List.of(
                        new Tag().name("auth-controller").description("Register / login / current user"),
                        new Tag().name("activity-controller").description("Public catalog and tour listing management"),
                        new Tag().name("schedule-controller").description("Slots and dynamic pricing"),
                        new Tag().name("booking-controller").description("Atomic seat booking and status changes"),
                        new Tag().name("payment-controller").description("Simulated UPI / Card / NetBanking payments"),
                        new Tag().name("message-controller").description("Traveler-operator coordination threads"),
                        new Tag().name("operator-controller").description("Operator workspace (Angular dashboard and manifest)"),
                        new Tag().name("admin-controller").description("Moderation, operator verification, metrics")));
    }
}
