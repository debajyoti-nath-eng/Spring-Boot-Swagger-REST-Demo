package com.example.product.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.product.entity.Category;
import com.example.product.entity.Product;
import com.example.product.entity.ProductStatus;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** JPA slice test against H2 with the 6 demo products from data.sql; rolled back after every test. */
@DataJpaTest
class ProductRepositoryTest {

    @Autowired
    private ProductRepository repository;

    @Test
    void searchWithoutFiltersReturnsEverything() {
        assertThat(repository.search(null, null, null, null, PageRequest.of(0, 50)).getTotalElements()).isEqualTo(6);
    }

    @Test
    void searchFiltersByCategoryAndStatus() {
        Page<Product> page = repository.search(Category.ELECTRONICS, ProductStatus.ACTIVE, null, null,
                PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(Product::getSku).containsExactly("ELE-1001");
    }

    @Test
    void searchFiltersByPriceRangeAndSorts() {
        Page<Product> page = repository.search(null, null, new BigDecimal("15"), new BigDecimal("30"),
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "price")));

        assertThat(page.getContent()).extracting(Product::getSku).containsExactly("HOM-3001", "ELE-1001", "SPO-4001");
    }

    @Test
    void skuChecksIgnoreCase() {
        Long id = repository.findAll(Sort.by("id")).get(0).getId();

        assertThat(repository.existsBySkuIgnoreCase("ele-1001")).isTrue();
        assertThat(repository.existsBySkuIgnoreCaseAndIdNot("ELE-1001", id)).isFalse();
    }
}
