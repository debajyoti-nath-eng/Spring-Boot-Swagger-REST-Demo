package com.example.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/**
 * A stable JSON shape for one page of results, instead of serialising Spring Data's {@link Page}.
 *
 * @param <T> the item type
 */
@Schema(description = "One page of results")
public record PageResponse<T>(
        List<T> content,
        @Schema(description = "Zero-based page number", example = "0") int page,
        @Schema(example = "20") int size,
        @Schema(example = "6") long totalElements,
        @Schema(example = "1") int totalPages) {

    /** Converts a Spring Data page, mapping each item with {@code mapper}. */
    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.getContent().stream().map(mapper).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
