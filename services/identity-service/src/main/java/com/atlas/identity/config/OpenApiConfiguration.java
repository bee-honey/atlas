package com.atlas.identity.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {
    @Bean
    public OpenAPI identityServiceOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Atlas Identity Service API")
                .description("APIs for managing identities within the Atlas platform")
                .version("1.0.0"));
    }
}
