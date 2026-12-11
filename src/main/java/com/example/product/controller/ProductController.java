package com.example.product.controller;

import com.example.product.dto.PageResponse;
import com.example.product.dto.ProductPatchRequest;
import com.example.product.dto.ProductRequest;
import com.example.product.dto.ProductResponse;
import com.example.product.entity.Category;
import com.example.product.entity.ProductStatus;
import com.example.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.net.URI;
import org.springframework.http.HttpMethod;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Product REST resource with every HTTP method, documented with OpenAPI annotations:
 *
 * <ul>
 *   <li>{@code GET /api/v1/products} - list with paging, sorting and filters (200)</li>
 *   <li>{@code POST /api/v1/products} - create (201 + Location + ETag)</li>
 *   <li>{@code OPTIONS /api/v1/products} - the supported methods (200 + Allow)</li>
 *   <li>{@code GET /api/v1/products/{id}} - read (200 + ETag, or 304 with If-None-Match)</li>
 *   <li>{@code HEAD /api/v1/products/{id}} - exists? and current ETag, no body</li>
 *   <li>{@code PUT /api/v1/products/{id}} - replace (200), optional If-Match (412)</li>
 *   <li>{@code PATCH /api/v1/products/{id}} - partial update (200), optional If-Match (412)</li>
 *   <li>{@code DELETE /api/v1/products/{id}} - delete (204)</li>
 *   <li>{@code OPTIONS /api/v1/products/{id}} - the supported methods (200 + Allow)</li>
 * </ul>
 *
 * <p>{@link Tag}, {@link Operation}, {@link Parameter} and {@link ApiResponse} add the descriptions that
 * springdoc cannot infer; paths, parameter types, bodies, constraints and the success status come from the
 * Spring MVC mapping itself. Constraints on parameters use Spring MVC's built-in method validation, so invalid
 * input becomes a 400 ProblemDetail.
 */
@RestController
@RequestMapping(ProductController.BASE_PATH)
@Tag(name = "Products", description = "Create, read, update and delete catalog products")
public class ProductController {

    /** Base path of the resource. */
    public static final String BASE_PATH = "/api/v1/products";

    /** RFC 7396 JSON Merge Patch media type, accepted by PATCH as well as plain JSON. */
    public static final String MERGE_PATCH_JSON = "application/merge-patch+json";

    private static final String PROBLEM_JSON = "application/problem+json";

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(operationId = "listProducts", summary = "List products",
            description = "Returns one page of products, optionally filtered by category, status and price range.")
    @ApiResponse(responseCode = "200", description = "A page of products")
    @ApiResponse(responseCode = "400", description = "Invalid paging, sorting or filter value",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public PageResponse<ProductResponse> list(
            @Parameter(description = "Only products in this category")
            @RequestParam(required = false) Category category,
            @Parameter(description = "Only products with this status")
            @RequestParam(required = false) ProductStatus status,
            @Parameter(description = "Lowest price, inclusive", example = "10.00")
            @RequestParam(required = false) @DecimalMin("0.00") BigDecimal minPrice,
            @Parameter(description = "Highest price, inclusive", example = "100.00")
            @RequestParam(required = false) @DecimalMin("0.00") BigDecimal maxPrice,
            @Parameter(description = "Zero-based page number")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size, 1 to 100")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @Parameter(description = "Property to sort by",
                    schema = @Schema(allowableValues = {"id", "name", "price", "stockQuantity"}, defaultValue = "id"))
            @RequestParam(defaultValue = "id") @Pattern(regexp = "id|name|price|stockQuantity") String sort,
            @Parameter(description = "Sort direction",
                    schema = @Schema(allowableValues = {"asc", "desc"}, defaultValue = "asc"))
            @RequestParam(defaultValue = "asc") @Pattern(regexp = "asc|desc") String direction) {
        return service.search(category, status, minPrice, maxPrice, page, size, sort, direction);
    }

    @PostMapping
    @Operation(operationId = "createProduct", summary = "Create a product")
    @ApiResponse(responseCode = "201", description = "Created; Location holds the URL of the new product",
            headers = {
                @Header(name = "Location", description = "URL of the new product", schema = @Schema(type = "string")),
                @Header(name = "ETag", description = "Entity tag of version 0", schema = @Schema(type = "string"))
            })
    @ApiResponse(responseCode = "400", description = "Invalid body",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(name = "validation", value = """
                            {"type":"https://example.com/problems/validation","title":"Validation failed",\
                            "status":400,"detail":"The request body has invalid fields",\
                            "instance":"/api/v1/products","errors":{"name":"must not be blank"}}""")))
    @ApiResponse(responseCode = "409", description = "The SKU is already used",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).eTag(created.etag()).body(created);
    }

    @RequestMapping(method = RequestMethod.OPTIONS)
    @Operation(operationId = "productCollectionOptions", summary = "Methods supported by the collection")
    @ApiResponse(responseCode = "200", description = "See the Allow header",
            headers = @Header(name = "Allow", schema = @Schema(type = "string", example = "GET,HEAD,POST,OPTIONS")))
    public ResponseEntity<Void> collectionOptions() {
        return ResponseEntity.ok()
                .allow(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.POST, HttpMethod.OPTIONS)
                .build();
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getProduct", summary = "Find a product by id",
            description = "Send If-None-Match with the ETag of a cached copy to get 304 when nothing changed.")
    @ApiResponse(responseCode = "200", description = "The product",
            headers = @Header(name = "ETag", schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "304", description = "Not modified since the given ETag", content = @Content)
    @ApiResponse(responseCode = "404", description = "No product with this id",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<ProductResponse> get(
            @Parameter(description = "Product id", example = "1") @PathVariable @Min(1) Long id,
            @Parameter(in = ParameterIn.HEADER, name = "If-None-Match", description = "ETag of a cached copy",
                    schema = @Schema(type = "string"))
            @RequestHeader(value = "If-None-Match", required = false) String ifNoneMatch) {
        ProductResponse product = service.findById(id);
        // Spring MVC compares the ETag with If-None-Match and turns this into 304 when they match.
        return ResponseEntity.ok().eTag(product.etag()).body(product);
    }

    @RequestMapping(value = "/{id}", method = RequestMethod.HEAD)
    @Operation(operationId = "headProduct", summary = "Check that a product exists and read its ETag")
    @ApiResponse(responseCode = "200", description = "It exists; no body",
            headers = @Header(name = "ETag", schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "404", description = "No product with this id", content = @Content)
    public ResponseEntity<Void> head(@Parameter(description = "Product id", example = "1") @PathVariable @Min(1) Long id) {
        return ResponseEntity.ok().eTag(service.findById(id).etag()).build();
    }

    @PutMapping("/{id}")
    @Operation(operationId = "replaceProduct", summary = "Replace a product",
            description = "Every field is replaced. Send If-Match with the current ETag to avoid lost updates.")
    @ApiResponse(responseCode = "200", description = "Replaced",
            headers = @Header(name = "ETag", schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", description = "Invalid body or id",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "No product with this id",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The SKU is used by another product",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "412", description = "If-Match does not match the current ETag",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<ProductResponse> replace(
            @Parameter(description = "Product id", example = "1") @PathVariable @Min(1) Long id,
            @Parameter(description = "Current ETag, for optimistic locking", example = "\"0\"")
            @RequestHeader(value = "If-Match", required = false) String ifMatch,
            @Valid @RequestBody ProductRequest request) {
        ProductResponse updated = service.replace(id, request, ifMatch);
        return ResponseEntity.ok().eTag(updated.etag()).body(updated);
    }

    @PatchMapping(value = "/{id}", consumes = {"application/json", MERGE_PATCH_JSON})
    @Operation(operationId = "patchProduct", summary = "Change some fields of a product",
            description = "Only the fields in the body are changed. Accepts application/json and "
                    + "application/merge-patch+json.")
    @ApiResponse(responseCode = "200", description = "Updated",
            headers = @Header(name = "ETag", schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", description = "Invalid body or id",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "No product with this id",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The SKU is used by another product",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "412", description = "If-Match does not match the current ETag",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<ProductResponse> patch(
            @Parameter(description = "Product id", example = "1") @PathVariable @Min(1) Long id,
            @Parameter(description = "Current ETag, for optimistic locking", example = "\"0\"")
            @RequestHeader(value = "If-Match", required = false) String ifMatch,
            @Valid @RequestBody ProductPatchRequest patch) {
        ProductResponse updated = service.patch(id, patch, ifMatch);
        return ResponseEntity.ok().eTag(updated.etag()).body(updated);
    }

    @DeleteMapping("/{id}")
    @Operation(operationId = "deleteProduct", summary = "Delete a product")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "No product with this id",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "Product id", example = "1") @PathVariable @Min(1) Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @RequestMapping(value = "/{id}", method = RequestMethod.OPTIONS)
    @Operation(operationId = "productItemOptions", summary = "Methods supported by a product")
    @ApiResponse(responseCode = "200", description = "See the Allow header",
            headers = @Header(name = "Allow",
                    schema = @Schema(type = "string", example = "GET,HEAD,PUT,PATCH,DELETE,OPTIONS")))
    public ResponseEntity<Void> itemOptions(@Parameter(description = "Product id", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok()
                .allow(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.PUT, HttpMethod.PATCH,
                        HttpMethod.DELETE, HttpMethod.OPTIONS)
                .build();
    }
}
