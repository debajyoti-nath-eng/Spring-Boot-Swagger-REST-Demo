package com.example.product.dto;

import com.example.product.entity.Category;
import com.example.product.entity.ProductStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/** A product as returned by the API. */
@Schema(description = "A product in the catalog")
public record ProductResponse(
        @Schema(example = "1", accessMode = Schema.AccessMode.READ_ONLY) Long id,
        @Schema(example = "ELE-1001") String sku,
        @Schema(example = "Wireless Mouse") String name,
        @Schema(nullable = true) String description,
        Category category,
        @Schema(example = "24.99") BigDecimal price,
        @Schema(example = "150") Integer stockQuantity,
        ProductStatus status,
        @Schema(description = "Optimistic-locking version; the ETag header is this number in quotes",
                example = "0", accessMode = Schema.AccessMode.READ_ONLY) Long version) {

    /** The HTTP entity tag for this version, for example {@code "3"} (quotes included). */
    @JsonIgnore
    public String etag() {
        return "\"" + version + "\"";
    }
}
