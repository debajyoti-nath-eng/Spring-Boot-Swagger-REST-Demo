package com.example.product.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.product.TestData;
import com.example.product.dto.ProductPatchRequest;
import com.example.product.dto.ProductRequest;
import com.example.product.entity.Category;
import com.example.product.entity.Product;
import com.example.product.entity.ProductStatus;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Plain JUnit 5 test: the mapper has no dependencies, so no Spring and no mocks are needed. */
class ProductMapperTest {

    private final ProductMapper mapper = new ProductMapper();

    @Test
    void toEntityNormalisesTheSkuAndTrimsText() {
        ProductRequest request = new ProductRequest(" key-7001 ", "  Keyboard ", null, Category.ELECTRONICS,
                new BigDecimal("10"), 1, ProductStatus.ACTIVE);

        Product p = mapper.toEntity(request);

        assertThat(p.getId()).isNull();
        assertThat(p.getSku()).isEqualTo("KEY-7001");
        assertThat(p.getName()).isEqualTo("Keyboard");
        assertThat(p.getDescription()).isNull();
    }

    @Test
    void applyPatchChangesOnlyTheFieldsThatAreSent() {
        Product p = TestData.entity(1, 0);

        mapper.applyPatch(new ProductPatchRequest(null, null, null, null, new BigDecimal("79.00"), 5, null), p);

        assertThat(p.getPrice()).isEqualByComparingTo("79.00");
        assertThat(p.getStockQuantity()).isEqualTo(5);
        assertThat(p.getName()).isEqualTo("Mechanical Keyboard");
        assertThat(p.getStatus()).isEqualTo(ProductStatus.ACTIVE);
    }

    @Test
    void toResponseCopiesEveryFieldAndBuildsAQuotedEtag() {
        assertThat(mapper.toResponse(TestData.entity(4, 2))).isEqualTo(TestData.response(4, 2));
        assertThat(TestData.response(4, 2).etag()).isEqualTo("\"2\"");
    }
}
