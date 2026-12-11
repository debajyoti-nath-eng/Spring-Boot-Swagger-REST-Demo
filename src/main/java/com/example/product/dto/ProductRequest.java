package com.example.product.dto;

import com.example.product.entity.Category;
import com.example.product.entity.ProductStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Body of {@code POST /products} and {@code PUT /products/{id}}. springdoc turns the Bean Validation
 * constraints into OpenAPI schema keywords ({@code required}, {@code maxLength}, {@code pattern},
 * {@code minimum}, {@code maximum}); {@link Schema} adds descriptions and examples.
 */
@Schema(description = "Data needed to create or replace a product")
public record ProductRequest(
        @Schema(description = "Stock keeping unit: three capital letters, a dash and 4-6 digits",
                example = "ELE-1001")
        @NotBlank @Pattern(regexp = "^[A-Z]{3}-\\d{4,6}$") String sku,

        @Schema(example = "Wireless Mouse")
        @NotBlank @Size(max = 100) String name,

        @Schema(description = "Optional long description", example = "Ergonomic 2.4 GHz mouse with USB receiver",
                nullable = true)
        @Size(max = 500) String description,

        @NotNull Category category,

        @Schema(description = "Unit price in EUR", example = "24.99")
        @NotNull @DecimalMin("0.01") @DecimalMax("99999.99") BigDecimal price,

        @Schema(example = "150")
        @NotNull @Min(0) @Max(1_000_000) Integer stockQuantity,

        @NotNull ProductStatus status) {
}
