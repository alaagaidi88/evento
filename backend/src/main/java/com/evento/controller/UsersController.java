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
@RequestMapping(path="/api/users", produces="application/json")
public class UsersController {
    private final Accounts accounts;
    public UsersController(Accounts accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserView> list(@RequestParam(defaultValue="0") @Min(0) @Max(1000000) int page,@RequestParam(defaultValue="24") @Min(1) @Max(100) int size) {
        return accounts.list(page,size);
    }

    @PatchMapping("/{id}/role")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('ADMIN')")
    public UserView role(Principal p,@PathVariable long id,@Valid @RequestBody RoleChange input) {
        return accounts.role(name(p),id,input);
    }

    @GetMapping("/{id}")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('ADMIN')")
    public UserView details(@PathVariable long id) {
        return accounts.details(id);
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name="basicAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Principal p,@PathVariable long id) {
        accounts.delete(name(p),id);
    }
    private static String name(Principal p) { return p == null ? null : p.getName(); }
}
