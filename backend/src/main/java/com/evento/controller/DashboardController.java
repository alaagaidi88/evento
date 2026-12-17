package com.evento.controller;

import com.evento.dto.Api.*;
import com.evento.model.Types.*;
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
@RequestMapping(path="/api/dashboard", produces="application/json")
public class DashboardController {
    private final Analytics analytics;
    public DashboardController(Analytics analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/statistics")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZER')")
    public Statistics statistics(Principal p) {
        return analytics.statistics(name(p));
    }
    private static String name(Principal p) { return p == null ? null : p.getName(); }
}
