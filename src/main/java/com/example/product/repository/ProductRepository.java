package com.example.product.repository;

import com.example.product.entity.Category;
import com.example.product.entity.Product;
import com.example.product.entity.ProductStatus;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data JPA repository: CRUD from {@link JpaRepository}, plus the queries the API needs. */
public interface ProductRepository extends JpaRepository<Product, Long> {

    /** Derived query: is the SKU already used (ignoring case)? */
    boolean existsBySkuIgnoreCase(String sku);

    /** Derived query: is the SKU used by a product other than {@code id}? */
    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

    /**
     * JPQL search with optional filters; a {@code null} parameter means "no filter".
     *
     * @param category the category to match, or {@code null}
     * @param status   the status to match, or {@code null}
     * @param minPrice the lowest price (inclusive), or {@code null}
     * @param maxPrice the highest price (inclusive), or {@code null}
     * @param pageable page number, size and sort order
     * @return one page of matching products
     */
    @Query("""
            select p from Product p
            where (:category is null or p.category = :category)
              and (:status is null or p.status = :status)
              and (:minPrice is null or p.price >= :minPrice)
              and (:maxPrice is null or p.price <= :maxPrice)
            """)
    Page<Product> search(@Param("category") Category category,
                         @Param("status") ProductStatus status,
                         @Param("minPrice") BigDecimal minPrice,
                         @Param("maxPrice") BigDecimal maxPrice,
                         Pageable pageable);
}
