package com.example.directory.common;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Title and description shown at the top of Swagger UI. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI employeeDirectoryApi() {
        return new OpenAPI().info(new Info()
                .title("Employee Directory API")
                .version("1.0.0")
                .description("List, search, create, update and deactivate employees. "
                        + "Errors always use the ApiError shape with per-field messages."));
    }
}
