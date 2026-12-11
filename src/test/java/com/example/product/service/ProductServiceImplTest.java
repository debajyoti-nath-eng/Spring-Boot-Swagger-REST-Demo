package com.example.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.example.product.TestData;
import com.example.product.dto.PageResponse;
import com.example.product.dto.ProductPatchRequest;
import com.example.product.dto.ProductResponse;
import com.example.product.entity.Category;
import com.example.product.entity.Product;
import com.example.product.entity.ProductStatus;
import com.example.product.exception.DuplicateSkuException;
import com.example.product.exception.PreconditionFailedException;
import com.example.product.exception.ProductNotFoundException;
import com.example.product.mapper.ProductMapper;
import com.example.product.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Unit tests of the service with Mockito: the repository is a {@link Mock}, the real mapper is a {@link Spy},
 * and {@link InjectMocks} builds the service through its constructor. No Spring context is started.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository repository;

    @Spy
    private ProductMapper mapper = new ProductMapper();

    @InjectMocks
    private ProductServiceImpl service;

    @Captor
    private ArgumentCaptor<Product> productCaptor;

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        void savesTheMappedEntity() {
            given(repository.existsBySkuIgnoreCase("KEY-7001")).willReturn(false);
            given(repository.save(any(Product.class))).willReturn(TestData.entity(7, 0));

            ProductResponse created = service.create(TestData.request());

            then(repository).should().save(productCaptor.capture());
            assertThat(productCaptor.getValue().getId()).isNull();
            assertThat(productCaptor.getValue().getSku()).isEqualTo("KEY-7001");
            assertThat(created.id()).isEqualTo(7L);
            then(mapper).should().toEntity(TestData.request());
        }

        @Test
        void rejectsADuplicateSkuWithoutSaving() {
            given(repository.existsBySkuIgnoreCase("KEY-7001")).willReturn(true);

            assertThatThrownBy(() -> service.create(TestData.request()))
                    .isInstanceOf(DuplicateSkuException.class)
                    .hasMessage("SKU KEY-7001 is already in use");
            then(repository).should(never()).save(any());
        }
    }

    @Nested
    @DisplayName("findById")
    class FindById {

        @Test
        void returnsTheProduct() {
            given(repository.findById(1L)).willReturn(Optional.of(TestData.entity(1, 3)));

            assertThat(service.findById(1L)).isEqualTo(TestData.response(1, 3));
        }

        @Test
        void throwsNotFoundForAnUnknownId() {
            given(repository.findById(9L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.findById(9L)).isInstanceOf(ProductNotFoundException.class)
                    .hasMessage("No product with id 9");
        }
    }

    @Nested
    @DisplayName("replace (PUT)")
    class Replace {

        @ParameterizedTest(name = "If-Match {0} is accepted")
        @ValueSource(strings = {"\"2\"", "W/\"2\"", "*"})
        void acceptsAMatchingWeakOrWildcardIfMatch(String ifMatch) {
            Product stored = TestData.entity(1, 2);
            given(repository.findById(1L)).willReturn(Optional.of(stored));
            given(repository.saveAndFlush(stored)).willReturn(stored);

            assertThat(service.replace(1L, TestData.request(), ifMatch).version()).isEqualTo(2L);
            then(repository).should().existsBySkuIgnoreCaseAndIdNot("KEY-7001", 1L);
        }

        @Test
        void rejectsAStaleIfMatchWithoutSaving() {
            given(repository.findById(1L)).willReturn(Optional.of(TestData.entity(1, 3)));

            assertThatThrownBy(() -> service.replace(1L, TestData.request(), "\"2\""))
                    .isInstanceOf(PreconditionFailedException.class);
            then(repository).should(never()).saveAndFlush(any());
        }

        @Test
        void rejectsASkuUsedByAnotherProduct() {
            given(repository.findById(1L)).willReturn(Optional.of(TestData.entity(1, 0)));
            given(repository.existsBySkuIgnoreCaseAndIdNot("KEY-7001", 1L)).willReturn(true);

            assertThatThrownBy(() -> service.replace(1L, TestData.request(), null))
                    .isInstanceOf(DuplicateSkuException.class);
        }
    }

    @Nested
    @DisplayName("patch (PATCH)")
    class Patch {

        @Test
        void changesOnlyTheSentFields() {
            Product stored = TestData.entity(1, 0);
            given(repository.findById(1L)).willReturn(Optional.of(stored));
            given(repository.saveAndFlush(stored)).willReturn(stored);

            ProductResponse r = service.patch(1L,
                    new ProductPatchRequest(null, null, null, null, null, 0, ProductStatus.OUT_OF_STOCK), null);

            assertThat(r.stockQuantity()).isZero();
            assertThat(r.status()).isEqualTo(ProductStatus.OUT_OF_STOCK);
            assertThat(r.price()).isEqualByComparingTo("89.00");
            then(repository).should(never()).existsBySkuIgnoreCaseAndIdNot(anyString(), any());
        }

        @Test
        void throwsNotFoundForAnUnknownId() {
            given(repository.findById(2L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.patch(2L,
                    new ProductPatchRequest(null, "x", null, null, null, null, null), null))
                    .isInstanceOf(ProductNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        void deletesAnExistingProduct() {
            given(repository.existsById(3L)).willReturn(true);

            service.delete(3L);

            then(repository).should().deleteById(3L);
        }

        @Test
        void throwsNotFoundAndDeletesNothing() {
            given(repository.existsById(3L)).willReturn(false);

            assertThatThrownBy(() -> service.delete(3L)).isInstanceOf(ProductNotFoundException.class);
            then(repository).should().existsById(3L);
            verifyNoMoreInteractions(repository);
        }
    }

    @Nested
    @DisplayName("search")
    class Search {

        @Captor
        private ArgumentCaptor<Pageable> pageableCaptor;

        @Test
        void passesFiltersPagingAndSortingToTheRepository() {
            given(repository.search(eq(Category.BOOKS), isNull(), eq(new BigDecimal("10")), isNull(), any()))
                    .willReturn(new PageImpl<>(List.of(TestData.entity(1, 0)), PageRequest.of(0, 10), 1));

            PageResponse<ProductResponse> page =
                    service.search(Category.BOOKS, null, new BigDecimal("10"), null, 0, 10, "price", "desc");

            then(repository).should().search(eq(Category.BOOKS), isNull(), eq(new BigDecimal("10")), isNull(),
                    pageableCaptor.capture());
            assertThat(pageableCaptor.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "price"));
            assertThat(page.content()).hasSize(1);
            assertThat(page.totalElements()).isEqualTo(1);
        }

        @Test
        void rejectsAnUnknownSortPropertyAndAnInvertedPriceRange() {
            assertThatThrownBy(() -> service.search(null, null, null, null, 0, 20, "sku", "asc"))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> service.search(null, null, new BigDecimal("50"), new BigDecimal("10"),
                    0, 20, "id", "asc"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("minPrice");
            then(repository).shouldHaveNoInteractions();
        }
    }
}
