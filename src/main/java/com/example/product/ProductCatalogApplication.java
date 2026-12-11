package com.example.product;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Product Catalog API.
 *
 * <p>The API is documented with the OpenAPI 3 (Swagger) standard, code-first: springdoc-openapi reads the
 * controllers, the {@code io.swagger.v3.oas.annotations} annotations and the Bean Validation constraints, and
 * serves the specification at {@code /v3/api-docs} (JSON) and {@code /v3/api-docs.yaml}, with Swagger UI at
 * {@code /swagger-ui.html}. A copy of the specification is committed in {@code docs/openapi.yaml}, and a test
 * fails the build when the code and that file differ.
 */
@SpringBootApplication
public class ProductCatalogApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProductCatalogApplication.class, args);
    }
}
