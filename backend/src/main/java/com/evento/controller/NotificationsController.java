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
@RequestMapping(path="/api/notifications", produces="application/json")
public class NotificationsController {
    private final Bookings bookings;
    public NotificationsController(Bookings bookings) {
        this.bookings = bookings;
    }

    @GetMapping
    @SecurityRequirement(name="basicAuth")
    public List<NotificationView> list(Principal p,@RequestParam(defaultValue="0") @Min(0) @Max(1000000) int page,@RequestParam(defaultValue="24") @Min(1) @Max(100) int size) {
        return bookings.notifications(name(p),page,size);
    }

    @PatchMapping("/{id}/read")
    @SecurityRequirement(name="basicAuth")
    public NotificationView read(Principal p,@PathVariable long id) {
        return bookings.read(name(p),id);
    }
    private static String name(Principal p) { return p == null ? null : p.getName(); }
}
