package com.example.product.service;

import com.example.product.dto.PageResponse;
import com.example.product.dto.ProductPatchRequest;
import com.example.product.dto.ProductRequest;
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
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Default {@link ProductService}: business rules first, then the repository. */
@Service
@Transactional
public class ProductServiceImpl implements ProductService {

    /** Properties a client may sort by; anything else is rejected. */
    static final Set<String> SORTABLE = Set.of("id", "name", "price", "stockQuantity");

    private final ProductRepository repository;
    private final ProductMapper mapper;

    public ProductServiceImpl(ProductRepository repository, ProductMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(Category category, ProductStatus status, BigDecimal minPrice,
                                                BigDecimal maxPrice, int page, int size, String sort,
                                                String direction) {
        if (!SORTABLE.contains(sort)) {
            throw new IllegalArgumentException("Cannot sort by " + sort);
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("minPrice must not be greater than maxPrice");
        }
        Sort order = Sort.by(Sort.Direction.fromString(direction), sort);
        return PageResponse.from(
                repository.search(category, status, minPrice, maxPrice, PageRequest.of(page, size, order)),
                mapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return mapper.toResponse(load(id));
    }

    @Override
    public ProductResponse create(ProductRequest request) {
        String sku = request.sku().trim().toUpperCase();
        if (repository.existsBySkuIgnoreCase(sku)) {
            throw new DuplicateSkuException(sku);
        }
        return mapper.toResponse(repository.save(mapper.toEntity(request)));
    }

    @Override
    public ProductResponse replace(Long id, ProductRequest request, String ifMatch) {
        Product product = load(id);
        checkIfMatch(ifMatch, product);
        checkSkuFree(request.sku(), id);
        mapper.copy(request, product);
        return mapper.toResponse(repository.saveAndFlush(product));
    }

    @Override
    public ProductResponse patch(Long id, ProductPatchRequest patch, String ifMatch) {
        Product product = load(id);
        checkIfMatch(ifMatch, product);
        if (patch.sku() != null) {
            checkSkuFree(patch.sku(), id);
        }
        mapper.applyPatch(patch, product);
        return mapper.toResponse(repository.saveAndFlush(product));
    }

    @Override
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ProductNotFoundException(id);
        }
        repository.deleteById(id);
    }

    private Product load(Long id) {
        return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    private void checkSkuFree(String sku, Long id) {
        String normalised = sku.trim().toUpperCase();
        if (repository.existsBySkuIgnoreCaseAndIdNot(normalised, id)) {
            throw new DuplicateSkuException(normalised);
        }
    }

    /** If-Match is optional; when sent it must be {@code *} or the current ETag (weak prefix ignored). */
    private static void checkIfMatch(String ifMatch, Product product) {
        if (ifMatch == null || ifMatch.isBlank() || ifMatch.trim().equals("*")) {
            return;
        }
        String current = "\"" + product.getVersion() + "\"";
        String given = ifMatch.trim().replaceFirst("^W/", "");
        if (!given.equals(current)) {
            throw new PreconditionFailedException(ifMatch.trim(), current);
        }
    }
}
