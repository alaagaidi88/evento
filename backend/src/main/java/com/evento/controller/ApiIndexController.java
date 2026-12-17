package com.evento.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Hidden
@Controller
public class ApiIndexController {
    @GetMapping({"/api", "/api/"})
    public String index() {
        return "redirect:/swagger-ui.html";
    }
}
