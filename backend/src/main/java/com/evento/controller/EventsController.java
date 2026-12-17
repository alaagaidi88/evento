package com.evento.controller;

import com.evento.dto.Api.*;
import com.evento.model.Types.*;
import com.evento.service.Catalog;
import com.evento.service.Analytics;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path="/api/events", produces="application/json")
public class EventsController {
    private final Catalog catalog;
    private final Analytics analytics;
    public EventsController(Catalog catalog, Analytics analytics) {
        this.catalog = catalog;
        this.analytics = analytics;
    }

    @GetMapping
    public List<EventView> list(Principal p,
        @RequestParam(defaultValue="false") boolean manage,
        @RequestParam(defaultValue="") @Size(max=150) String q,
        @RequestParam(required=false) EventCategory category,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(defaultValue="soonest") String sort,
        @RequestParam(defaultValue="false") boolean upcoming,
        @RequestParam(defaultValue="0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue="24") @Min(1) @Max(100) int size) {
        return catalog.events(name(p),manage,q,category,date,sort,upcoming,page,size);
    }

    @GetMapping("/{id}")
    public EventView details(Principal p,@PathVariable long id) {
        return catalog.event(name(p),id);
    }

    @GetMapping("/popular")
    public List<PopularEvent> popular() {
        return analytics.popular(null,true);
    }

    @PostMapping
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZER')")
    @ResponseStatus(HttpStatus.CREATED)
    public EventView create(Principal p,@Valid @RequestBody EventInput input) {
        return catalog.saveEvent(name(p),null,input);
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZER')")
    public EventView update(Principal p,@PathVariable long id,@Valid @RequestBody EventInput input) {
        return catalog.saveEvent(name(p),id,input);
    }

    @PatchMapping("/{id}/status")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZER')")
    public EventView state(Principal p,@PathVariable long id,@Valid @RequestBody EventState input) {
        return catalog.eventState(name(p),id,input);
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Principal p,@PathVariable long id) {
        catalog.deleteEvent(name(p),id);
    }
    private static String name(Principal p) { return p == null ? null : p.getName(); }
}
