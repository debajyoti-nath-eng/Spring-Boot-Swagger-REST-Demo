package com.example.product.mapper;

import com.example.product.dto.ProductPatchRequest;
import com.example.product.dto.ProductRequest;
import com.example.product.dto.ProductResponse;
import com.example.product.entity.Product;
import org.springframework.stereotype.Component;

/** Converts between the {@link Product} entity and the API records. */
@Component
public class ProductMapper {

    /** Creates a new (unsaved) entity from a request. */
    public Product toEntity(ProductRequest request) {
        Product p = new Product();
        copy(request, p);
        return p;
    }

    /** Overwrites every field of {@code target} (PUT semantics). */
    public void copy(ProductRequest request, Product target) {
        target.setSku(request.sku().trim().toUpperCase());
        target.setName(request.name().trim());
        target.setDescription(request.description() == null ? null : request.description().trim());
        target.setCategory(request.category());
        target.setPrice(request.price());
        target.setStockQuantity(request.stockQuantity());
        target.setStatus(request.status());
    }

    /** Copies only the non-null fields (PATCH semantics). */
    public void applyPatch(ProductPatchRequest patch, Product target) {
        if (patch.sku() != null) {
            target.setSku(patch.sku().trim().toUpperCase());
        }
        if (patch.name() != null) {
            target.setName(patch.name().trim());
        }
        if (patch.description() != null) {
            target.setDescription(patch.description().trim());
        }
        if (patch.category() != null) {
            target.setCategory(patch.category());
        }
        if (patch.price() != null) {
            target.setPrice(patch.price());
        }
        if (patch.stockQuantity() != null) {
            target.setStockQuantity(patch.stockQuantity());
        }
        if (patch.status() != null) {
            target.setStatus(patch.status());
        }
    }

    /** Converts an entity to the response record. */
    public ProductResponse toResponse(Product p) {
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(), p.getCategory(),
                p.getPrice(), p.getStockQuantity(), p.getStatus(), p.getVersion());
    }
}
