package com.evento.controller;

import com.evento.dto.Api.*;
import com.evento.model.Types.*;
import com.evento.service.Accounts;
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
@RequestMapping(path="/api/auth", produces="application/json")
public class AuthController {
    private final Accounts accounts;
    public AuthController(Accounts accounts) {
        this.accounts = accounts;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserView register(@Valid @RequestBody Registration input) {
        return accounts.register(input);
    }

    @GetMapping("/me")
    @SecurityRequirement(name="basicAuth")
    public UserView profile(Principal p) {
        return accounts.profile(name(p));
    }

    @PutMapping("/me")
    @SecurityRequirement(name="basicAuth")
    public UserView profile(Principal p,@Valid @RequestBody Profile input) {
        return accounts.update(name(p),input);
    }

    @PostMapping("/logout")
    @SecurityRequirement(name="basicAuth")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout() {
    }
    private static String name(Principal p) { return p == null ? null : p.getName(); }
}
