package com.ethica.marketplace.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Visit /swagger-ui.html once the app is running — every endpoint from every
// @RestController is auto-discovered by springdoc, no per-endpoint annotation
// required. This class adds: API title/description, and a "bearerAuth" scheme
// so the UI shows an Authorize button — click it, paste an accessToken from
// /api/auth/login (no "Bearer " prefix needed, the UI adds that), and every
// subsequent "Try it out" call on a protected endpoint sends it automatically.
//
// Deliberately NOT applied as a global security requirement — that would put
// a padlock on every operation, including public ones like /api/auth/login,
// which would be misleading. Instead, @SecurityRequirement("bearerAuth") is
// added at the class level on each controller that is entirely protected
// (see e.g. AddressController, CartController, OrderController) — controllers
// that mix public and protected endpoints (ProductController, CategoryController,
// ReviewController) are left unannotated; Spring Security still enforces the
// real rules regardless of what the docs show, this only affects the padlock icon.
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI marketplaceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Marketplace API")
                        .description("Jumia-style multi-vendor e-commerce backend. "
                                + "Public endpoints (auth, product/category browsing, health, "
                                + "payment webhook) need no token. Endpoints with a padlock icon "
                                + "need a Bearer access token — log in via POST /api/auth/login, "
                                + "then click Authorize above and paste the accessToken.")
                        .version("v1")
                        .contact(new Contact().name("Marketplace Backend")))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
