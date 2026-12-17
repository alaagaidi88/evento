package com.evento.controller;

import com.evento.dto.Api.*;
import com.evento.model.Types.*;
import com.evento.service.Catalog;
import com.evento.service.Bookings;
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
@RequestMapping(path="/api/sessions", produces="application/json")
public class SessionsController {
    private final Catalog catalog;
    private final Bookings bookings;
    public SessionsController(Catalog catalog, Bookings bookings) {
        this.catalog = catalog;
        this.bookings = bookings;
    }

    @GetMapping
    public List<SessionView> list(Principal p,@RequestParam(defaultValue="false") boolean manage,@RequestParam(required=false) Long eventId,@RequestParam(required=false) Long venueId,@RequestParam(defaultValue="0") @Min(0) @Max(1000000) int page,@RequestParam(defaultValue="24") @Min(1) @Max(100) int size) {
        return catalog.sessions(name(p),manage,eventId,venueId,page,size);
    }

    @GetMapping("/{id}")
    public SessionView details(Principal p,@PathVariable long id) {
        return catalog.session(name(p),id);
    }

    @GetMapping("/{id}/availability")
    public List<SeatView> availability(@PathVariable long id) {
        return bookings.availability(id);
    }

    @PostMapping
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZER')")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionView create(Principal p,@Valid @RequestBody SessionInput input) {
        return catalog.saveSession(name(p),null,input);
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZER')")
    public SessionView update(Principal p,@PathVariable long id,@Valid @RequestBody SessionInput input) {
        return catalog.saveSession(name(p),id,input);
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Principal p,@PathVariable long id) {
        catalog.deleteSession(name(p),id);
    }
    private static String name(Principal p) { return p == null ? null : p.getName(); }
}
