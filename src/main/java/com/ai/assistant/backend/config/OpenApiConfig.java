package com.ai.assistant.backend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI aiAssistantOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("AI Assistant API")
                        .version("v1")
                        .description("Public API for the AI Assistant backend.")
                        .contact(new Contact().name("AI Assistant Team")));
    }
}
