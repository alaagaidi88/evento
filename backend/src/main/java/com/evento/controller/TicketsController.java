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
@RequestMapping(path="/api/tickets", produces="application/json")
public class TicketsController {
    private final Bookings bookings;
    public TicketsController(Bookings bookings) {
        this.bookings = bookings;
    }

    @GetMapping("/{code}")
    @SecurityRequirement(name="basicAuth")
    public TicketView details(Principal p,@PathVariable String code) {
        return bookings.ticket(name(p),code);
    }

    @GetMapping("/verify/{code}")
    public Verification verify(@PathVariable String code) {
        return bookings.verify(code);
    }
    private static String name(Principal p) { return p == null ? null : p.getName(); }
}
