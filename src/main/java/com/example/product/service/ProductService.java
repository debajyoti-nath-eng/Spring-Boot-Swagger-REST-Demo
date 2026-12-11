package com.example.product.service;

import com.example.product.dto.PageResponse;
import com.example.product.dto.ProductPatchRequest;
import com.example.product.dto.ProductRequest;
import com.example.product.dto.ProductResponse;
import com.example.product.entity.Category;
import com.example.product.entity.ProductStatus;
import java.math.BigDecimal;

/**
 * Business operations on products. The controller depends on this interface, so controller tests can
 * replace it with a Mockito mock.
 */
public interface ProductService {

    /** One page of products, optionally filtered by category, status and price range. */
    PageResponse<ProductResponse> search(Category category, ProductStatus status, BigDecimal minPrice,
                                         BigDecimal maxPrice, int page, int size, String sort, String direction);

    /** One product; throws {@code ProductNotFoundException} if the id does not exist. */
    ProductResponse findById(Long id);

    /** Creates a product; throws {@code DuplicateSkuException} if the SKU is taken. */
    ProductResponse create(ProductRequest request);

    /** Replaces every field (PUT). {@code ifMatch} is the optional If-Match header. */
    ProductResponse replace(Long id, ProductRequest request, String ifMatch);

    /** Changes only the fields sent (PATCH). {@code ifMatch} is the optional If-Match header. */
    ProductResponse patch(Long id, ProductPatchRequest patch, String ifMatch);

    /** Deletes a product; throws {@code ProductNotFoundException} if the id does not exist. */
    void delete(Long id);
}
