package com.shortener.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Springdoc OpenAPI / Swagger UI metaadat konfiguráció.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI urlShortenerOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("URL Shortener API")
                        .version("1.0.0")
                        .description("Skálázható URL-rövidítő szolgáltatás HTTP 302 átirányítással, "
                                + "kattintás-statisztikával, IP-alapú rate limitinggel és Redis cache-sel."));
    }
}
