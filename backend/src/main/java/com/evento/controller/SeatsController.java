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
@RequestMapping(path="/api/seats", produces="application/json")
public class SeatsController {
    private final Catalog catalog;
    public SeatsController(Catalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SeatView> list(@RequestParam long venueId) {
        return catalog.seats(venueId);
    }

    @GetMapping("/{id}")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('ADMIN')")
    public SeatView details(@PathVariable long id) {
        return catalog.seat(id);
    }

    @PostMapping
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public SeatView create(@Valid @RequestBody SeatInput input) {
        return catalog.saveSeat(null,input);
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('ADMIN')")
    public SeatView update(@PathVariable long id,@Valid @RequestBody SeatInput input) {
        return catalog.saveSeat(id,input);
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        catalog.deleteSeat(id);
    }
}
