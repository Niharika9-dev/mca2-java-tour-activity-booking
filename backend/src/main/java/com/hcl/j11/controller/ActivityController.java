package com.hcl.j11.controller;

import com.hcl.j11.dto.activity.ActivityRequest;
import com.hcl.j11.dto.activity.ActivityResponse;
import com.hcl.j11.dto.activity.TourDetailResponse;
import com.hcl.j11.entity.enums.ActivityCategory;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.service.ActivityService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Tour catalog & listing management.
 * <ul>
 *   <li>GET    /api/v1/activities?city|destination=&amp;category=&amp;maxPrice=&amp;date=&amp;q|keyword=   (public)</li>
 *   <li>GET    /api/v1/activities/cities                                                (public)</li>
 *   <li>GET    /api/v1/activities/{id}      TourDetail incl. itinerary &amp; inclusions    (public)</li>
 *   <li>POST   /api/v1/activities           OPERATOR (own) / ADMIN (with operatorId)</li>
 *   <li>PUT    /api/v1/activities/{id}      owning OPERATOR / ADMIN</li>
 *   <li>DELETE /api/v1/activities/{id}      owning OPERATOR / ADMIN (only without bookings)</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/activities")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    public List<ActivityResponse> search(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) ActivityCategory category,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String keyword) {
        return activityService.searchCatalog(city != null ? city : destination, category, maxPrice, date,
                q != null ? q : keyword);
    }

    @GetMapping("/cities")
    public List<String> cities() {
        return activityService.cities();
    }

    @GetMapping("/{id}")
    public TourDetailResponse detail(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal principal) {
        return activityService.getDetail(id, principal);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ResponseEntity<ActivityResponse> create(@Valid @RequestBody ActivityRequest request,
                                                   @AuthenticationPrincipal AppUserPrincipal principal) {
        ActivityResponse created = activityService.create(request, principal);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.activityId()).toUri()).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ActivityResponse update(@PathVariable Long id, @Valid @RequestBody ActivityRequest request,
                                   @AuthenticationPrincipal AppUserPrincipal principal) {
        return activityService.update(id, request, principal);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal principal) {
        activityService.delete(id, principal);
        return ResponseEntity.noContent().build();
    }
}
