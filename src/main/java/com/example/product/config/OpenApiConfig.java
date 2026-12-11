package com.example.product.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.servers.Server;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Document-level OpenAPI information (the {@code info}, {@code servers}, {@code tags} and
 * {@code externalDocs} sections) and the springdoc group that selects which paths are documented.
 *
 * <ul>
 *   <li>{@code /v3/api-docs} and {@code /v3/api-docs.yaml} - the OpenAPI 3.1 document</li>
 *   <li>{@code /v3/api-docs/products} - the "products" group only</li>
 *   <li>{@code /swagger-ui.html} - Swagger UI</li>
 * </ul>
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Product Catalog API",
                version = "1.0.0",
                description = "Code-first REST API documented with the OpenAPI 3 (Swagger) standard by "
                        + "springdoc-openapi. Errors use RFC 9457 problem details (application/problem+json).",
                contact = @Contact(name = "Debajyoti Nath", url = "https://github.com/debajyoti-nath-eng"),
                license = @License(name = "Apache 2.0", url = "https://www.apache.org/licenses/LICENSE-2.0")),
        servers = @Server(url = "http://localhost:8082", description = "Local"),
        tags = @Tag(name = "Products", description = "Create, read, update and delete catalog products"),
        externalDocs = @ExternalDocumentation(description = "Source code",
                url = "https://github.com/debajyoti-nath-eng/Spring-Boot-Swagger-REST-Demo"))
public class OpenApiConfig {

    /** The springdoc group served at {@code /v3/api-docs/products}. */
    @Bean
    GroupedOpenApi productsApi() {
        return GroupedOpenApi.builder()
                .group("products")
                .pathsToMatch("/api/v1/products/**")
                .build();
    }
}
