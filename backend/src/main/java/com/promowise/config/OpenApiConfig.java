package com.promowise.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI promoWiseOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("PromoWise AI API")
                .version("1.0.0")
                .description("AI-Driven Personalized Promotion and Inventory Alignment Planner REST APIs")
                .contact(new Contact().name("PromoWise AI Engineering")));
    }
}
