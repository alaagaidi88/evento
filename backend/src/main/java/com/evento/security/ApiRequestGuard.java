package com.evento.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Set;
import org.springframework.web.filter.OncePerRequestFilter;

final class ApiRequestGuard extends OncePerRequestFilter {
    private static final Set<String> SAFE = Set.of("GET","HEAD","OPTIONS");
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
        FilterChain chain) throws ServletException, IOException {
        // Cross-origin browser mutations must pass CORS preflight. CLI clients have no Origin.
        if (request.getRequestURI().startsWith("/api/") && !SAFE.contains(request.getMethod())
            && request.getHeader("Origin") != null && request.getHeader("X-Evento-Request") == null
            && !"same-origin".equals(request.getHeader("Sec-Fetch-Site"))) {
            response.setStatus(403);
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Browser write requests require X-Evento-Request\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
