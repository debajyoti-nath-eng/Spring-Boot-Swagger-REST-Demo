package com.example.product.dto;

import com.example.product.entity.Category;
import com.example.product.entity.ProductStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Body of {@code PATCH /products/{id}}: every field is optional and {@code null} means "leave unchanged".
 */
@Schema(description = "Fields to change; omitted fields keep their value")
public record ProductPatchRequest(
        @Schema(example = "ELE-1002") @Pattern(regexp = "^[A-Z]{3}-\\d{4,6}$") String sku,
        @Schema(example = "Wireless Mouse Pro") @Size(min = 1, max = 100)
        @Pattern(regexp = ".*\\S.*", message = "must not be blank") String name,
        @Size(max = 500) String description,
        Category category,
        @Schema(example = "19.99") @DecimalMin("0.01") @DecimalMax("99999.99") BigDecimal price,
        @Schema(example = "80") @Min(0) @Max(1_000_000) Integer stockQuantity,
        ProductStatus status) {
}
