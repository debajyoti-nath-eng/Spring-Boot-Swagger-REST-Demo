package com.example.product;

import com.example.product.dto.ProductRequest;
import com.example.product.dto.ProductResponse;
import com.example.product.entity.Category;
import com.example.product.entity.Product;
import com.example.product.entity.ProductStatus;
import java.math.BigDecimal;

/** Shared test fixtures. */
public final class TestData {

    private TestData() {
    }

    public static ProductRequest request() {
        return new ProductRequest("KEY-7001", "Mechanical Keyboard", "Tenkeyless, brown switches",
                Category.ELECTRONICS, new BigDecimal("89.00"), 30, ProductStatus.ACTIVE);
    }

    public static Product entity(long id, long version) {
        Product p = new Product();
        p.setId(id);
        p.setSku("KEY-7001");
        p.setName("Mechanical Keyboard");
        p.setDescription("Tenkeyless, brown switches");
        p.setCategory(Category.ELECTRONICS);
        p.setPrice(new BigDecimal("89.00"));
        p.setStockQuantity(30);
        p.setStatus(ProductStatus.ACTIVE);
        p.setVersion(version);
        return p;
    }

    public static ProductResponse response(long id, long version) {
        return new ProductResponse(id, "KEY-7001", "Mechanical Keyboard", "Tenkeyless, brown switches",
                Category.ELECTRONICS, new BigDecimal("89.00"), 30, ProductStatus.ACTIVE, version);
    }
}
