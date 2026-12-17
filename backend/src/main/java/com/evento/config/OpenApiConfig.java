package com.evento.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info=@Info(title="EVENTO API", version="1.0", description="Venue scheduling, reservations and digital ticketing"))
@SecurityScheme(name="basicAuth", type=SecuritySchemeType.HTTP, scheme="basic")
public class OpenApiConfig {}
