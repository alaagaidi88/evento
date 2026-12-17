package com.evento.security;

import com.evento.service.Accounts;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean UserDetailsService details(Accounts accounts) {
        return email -> {
            var user = accounts.credentials(email);
            return User.withUsername(user.email).password(user.passwordHash).roles(user.role.name()).build();
        };
    }

    @Bean CorsConfigurationSource cors(@Value("${evento.origin}") String origin) {
        var config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(origin));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Accept", "Content-Type", "X-Evento-Request"));
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.cors(Customizer.withDefaults()).csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(cache -> cache.disable()).logout(logout -> logout.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api", "/api/").permitAll()
                .requestMatchers(HttpMethod.HEAD, "/api", "/api/").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/venues/recommendations").hasAnyRole("ADMIN","ORGANIZER")
                .requestMatchers(HttpMethod.GET, "/api/events", "/api/events/*", "/api/venues", "/api/venues/*",
                    "/api/sessions", "/api/sessions/*", "/api/sessions/*/availability", "/api/tickets/verify/*").permitAll()
                .anyRequest().authenticated())
            .httpBasic(basic -> basic.authenticationEntryPoint((req,res,e) -> {
                res.setStatus(401);
                res.setHeader("WWW-Authenticate", "Basic realm=\"EVENTO\"");
                res.setContentType("application/json");
                res.getWriter().write("{\"message\":\"Valid credentials are required\"}");
            }))
            .exceptionHandling(errors -> errors.accessDeniedHandler((req,res,e) -> {
                res.setStatus(403);
                res.setContentType("application/json");
                res.getWriter().write("{\"message\":\"This action is forbidden\"}");
            }))
            .addFilterBefore(new ApiRequestGuard(), org.springframework.security.web.authentication.www.BasicAuthenticationFilter.class)
            .build();
    }
}
