package com.evento.controller;

import com.evento.dto.Api.*;
import com.evento.model.Types.*;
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
@RequestMapping(path="/api/reservations", produces="application/json")
public class ReservationsController {
    private final Bookings bookings;
    public ReservationsController(Bookings bookings) {
        this.bookings = bookings;
    }

    @GetMapping
    @SecurityRequirement(name="basicAuth")
    public List<BookingView> list(Principal p,@RequestParam(defaultValue="0") @Min(0) @Max(1000000) int page,@RequestParam(defaultValue="24") @Min(1) @Max(100) int size) {
        return bookings.reservations(name(p),page,size);
    }

    @GetMapping("/{id}")
    @SecurityRequirement(name="basicAuth")
    public BookingView details(Principal p,@PathVariable long id) {
        return bookings.reservation(name(p),id);
    }

    @PostMapping
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingView create(Principal p,@Valid @RequestBody BookingInput input) {
        return bookings.create(name(p),input);
    }

    @PatchMapping("/{id}/cancel")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public BookingView cancel(Principal p,@PathVariable long id) {
        return bookings.cancel(name(p),id);
    }
    private static String name(Principal p) { return p == null ? null : p.getName(); }
}
