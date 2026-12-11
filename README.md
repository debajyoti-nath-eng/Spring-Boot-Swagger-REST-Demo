# Spring Boot Swagger REST Demo

A **Product Catalog** REST API built with Spring Boot 3.5 and Java 17, documented with the
**OpenAPI 3 (Swagger)** standard. The documentation is code-first: **springdoc-openapi** reads the Spring MVC
mappings, the `io.swagger.v3.oas.annotations` annotations and the Bean Validation constraints, and serves

- the OpenAPI 3.1 document at `/v3/api-docs` (JSON) and `/v3/api-docs.yaml`,
- **Swagger UI** at `/swagger-ui.html`.

A copy of the specification is committed in [`docs/openapi.yaml`](docs/openapi.yaml), and a test fails the build
when the code and that file differ, so every API change is visible in review.

Companion project: [Spring-Boot-RAML-REST-Demo](https://github.com/debajyoti-nath-eng/Spring-Boot-RAML-REST-Demo)
shows the same ideas with RAML 1.0.

## Features

- Every REST HTTP method: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `HEAD` and `OPTIONS`
- Correct status codes: `200`, `201` + `Location`, `204`, `304`, `400`, `404`, `405`, `409`, `412`, `415`
- `ETag` from the JPA `@Version`, conditional `GET` (`If-None-Match` -> `304`) and optimistic locking (`If-Match` -> `412`)
- `PATCH` with `application/json` or `application/merge-patch+json`
- Paging, whitelisted sorting and filtering (category, status, price range)
- Bean Validation, mapped by springdoc into `required`, `pattern`, `maxLength`, `minimum`, ...
- RFC 9457 `ProblemDetail` errors, documented per operation as `application/problem+json`
- OpenAPI annotations: `@OpenAPIDefinition`, `@Tag`, `@Operation`, `@Parameter`, `@ApiResponse`, `@Header`,
  `@Schema`, `@ExampleObject`; a springdoc `GroupedOpenApi`
- `prod` profile that hides the specification and Swagger UI
- JUnit 5 + Mockito unit tests, `@WebMvcTest` and `@DataJpaTest` slice tests, OpenAPI document tests, a spec
  drift test and an end-to-end test (50 tests), JaCoCo coverage report

## Package structure

```
src/main/java/com/example/product
├── ProductCatalogApplication.java   Spring Boot entry point
├── config/OpenApiConfig.java        @OpenAPIDefinition (info, servers, tags) + GroupedOpenApi
├── controller/ProductController     HTTP layer with OpenAPI annotations
├── service/ProductService(Impl)     business rules, transactions, ETag checks
├── repository/ProductRepository     Spring Data JPA + JPQL
├── entity/                          Product (JPA), Category, ProductStatus
├── dto/                             ProductRequest, ProductPatchRequest, ProductResponse, PageResponse (@Schema)
├── mapper/ProductMapper             entity <-> DTO
└── exception/                       domain exceptions + GlobalExceptionHandler (ProblemDetail)

docs/openapi.yaml                    the generated OpenAPI 3.1 specification, committed

src/test/java/com/example/product
├── service/ProductServiceImplTest          Mockito: @Mock, @Spy, @InjectMocks, @Captor, BDD given/then
├── controller/ProductControllerTest        @WebMvcTest + @MockitoBean, every HTTP method and error
├── repository/ProductRepositoryTest        @DataJpaTest on H2
├── mapper/ProductMapperTest                plain JUnit 5
├── openapi/OpenApiDocumentationTest        the served OpenAPI document and Swagger UI
├── openapi/OpenApiSpecDriftTest            docs/openapi.yaml == what the code produces
├── openapi/ProductionProfileTest           prod profile hides the docs
└── integration/ProductApiIntegrationTest   @SpringBootTest, full lifecycle
```

## Endpoints

| Method | Path | operationId | Result |
|---|---|---|---|
| `GET` | `/api/v1/products?category=&status=&minPrice=&maxPrice=&page=&size=&sort=&direction=` | `listProducts` | 200 page |
| `POST` | `/api/v1/products` | `createProduct` | 201 + `Location` + `ETag`; 400; 409 duplicate SKU |
| `OPTIONS` | `/api/v1/products` | `productCollectionOptions` | 200 + `Allow` |
| `GET` | `/api/v1/products/{id}` | `getProduct` | 200 + `ETag`; 304; 404 |
| `HEAD` | `/api/v1/products/{id}` | `headProduct` | 200 + `ETag`, no body; 404 |
| `PUT` | `/api/v1/products/{id}` | `replaceProduct` | 200; 400; 404; 409; 412 |
| `PATCH` | `/api/v1/products/{id}` | `patchProduct` | 200; 400; 404; 409; 412 |
| `DELETE` | `/api/v1/products/{id}` | `deleteProduct` | 204; 404 |
| `OPTIONS` | `/api/v1/products/{id}` | `productItemOptions` | 200 + `Allow` |

## Quick start

Requires JDK 17 or later. The Maven wrapper downloads Maven 3.9.11.

```bash
./mvnw verify                      # build, run the 50 tests, coverage in target/site/jacoco
./mvnw spring-boot:run             # http://localhost:8082/swagger-ui.html
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod   # API only, no docs
```

On Windows use `mvnw.cmd`.

## curl examples

```bash
curl -i "localhost:8082/api/v1/products?category=ELECTRONICS&sort=price&direction=desc"
curl -i -X POST localhost:8082/api/v1/products -H 'Content-Type: application/json' \
     -d '{"sku":"KEY-7001","name":"Keyboard","category":"ELECTRONICS","price":89,"stockQuantity":3,"status":"ACTIVE"}'
curl -I localhost:8082/api/v1/products/7                                      # HEAD
curl -i -X PATCH localhost:8082/api/v1/products/7 -H 'If-Match: "0"' \
     -H 'Content-Type: application/merge-patch+json' -d '{"price":79}'
curl -i -X OPTIONS localhost:8082/api/v1/products
curl -i -X DELETE localhost:8082/api/v1/products/7
curl localhost:8082/v3/api-docs.yaml
```

## Keeping docs/openapi.yaml up to date

`OpenApiSpecDriftTest` compares the served specification with `docs/openapi.yaml`. After an intended API change:

```bash
./mvnw test -Dtest=OpenApiSpecDriftTest -Dopenapi.update=true
```

then review and commit the updated file. The committed spec can feed other tools: OpenAPI Generator for clients,
Spectral for linting, Prism for a mock server, or openapi-diff for breaking-change checks.

## License

Apache License 2.0, see [LICENSE](LICENSE).
