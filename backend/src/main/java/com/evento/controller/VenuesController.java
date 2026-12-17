package com.evento.controller;

import com.evento.dto.Api.*;
import com.evento.model.Types.*;
import com.evento.service.Catalog;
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
@RequestMapping(path="/api/venues", produces="application/json")
public class VenuesController {
    private final Catalog catalog;
    public VenuesController(Catalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<VenueView> list(Principal p,@RequestParam(defaultValue="") @Size(max=150) String q,@RequestParam(required=false) VenueType type,@RequestParam(defaultValue="false") boolean manage,@RequestParam(defaultValue="0") @Min(0) @Max(1000000) int page,@RequestParam(defaultValue="24") @Min(1) @Max(100) int size) {
        return catalog.venues(q,type,manage && admin(p),page,size);
    }

    @GetMapping("/{id}")
    public VenueView details(Principal p,@PathVariable long id,@RequestParam(defaultValue="false") boolean manage) {
        return catalog.venue(id,manage && admin(p));
    }

    @PostMapping
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public VenueView create(@Valid @RequestBody VenueInput input) {
        return catalog.saveVenue(null,input);
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('ADMIN')")
    public VenueView update(@PathVariable long id,@Valid @RequestBody VenueInput input) {
        return catalog.saveVenue(id,input);
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        catalog.deleteVenue(id);
    }

    @GetMapping("/recommendations")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZER')")
    public List<Recommendation> recommend(@RequestParam @Min(1) @Max(100000) int audience,@RequestParam EventCategory category,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,@RequestParam @PositiveOrZero BigDecimal budget,@RequestParam(defaultValue="") @Size(max=500) String equipment) {
        return catalog.recommend(audience,category,date,budget,equipment);
    }
    private static boolean admin(Principal p) {
        return p instanceof org.springframework.security.core.Authentication a
            && a.getAuthorities().stream().anyMatch(role -> role.getAuthority().equals("ROLE_ADMIN"));
    }
}
