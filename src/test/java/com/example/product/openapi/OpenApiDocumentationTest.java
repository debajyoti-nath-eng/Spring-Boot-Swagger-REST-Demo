package com.example.product.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Checks the OpenAPI document that springdoc generates from the running application: the standard sections,
 * every operation with its operationId, the schemas derived from Bean Validation, and the documented errors.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private JsonNode doc;

    @BeforeEach
    void loadTheDocument() throws Exception {
        String body = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        doc = json.readTree(body);
    }

    @Test
    void theDocumentHasTheStandardTopLevelSections() {
        assertThat(doc.path("openapi").asText()).startsWith("3.1");
        assertThat(doc.at("/info/title").asText()).isEqualTo("Product Catalog API");
        assertThat(doc.at("/info/version").asText()).isEqualTo("1.0.0");
        assertThat(doc.at("/info/license/name").asText()).isEqualTo("Apache 2.0");
        assertThat(doc.at("/servers/0/url").asText()).isEqualTo("http://localhost:8082");
        assertThat(doc.at("/tags/0/name").asText()).isEqualTo("Products");
    }

    @Test
    void everyHttpMethodIsDocumentedWithItsOperationId() {
        Map<String, String> operations = new TreeMap<>();
        doc.path("paths").fields().forEachRemaining(path -> path.getValue().fields().forEachRemaining(op ->
                operations.put(op.getKey().toUpperCase() + " " + path.getKey(), op.getValue().path("operationId").asText())));

        assertThat(operations).containsExactlyInAnyOrderEntriesOf(Map.of(
                "GET /api/v1/products", "listProducts",
                "POST /api/v1/products", "createProduct",
                "OPTIONS /api/v1/products", "productCollectionOptions",
                "GET /api/v1/products/{id}", "getProduct",
                "HEAD /api/v1/products/{id}", "headProduct",
                "PUT /api/v1/products/{id}", "replaceProduct",
                "PATCH /api/v1/products/{id}", "patchProduct",
                "DELETE /api/v1/products/{id}", "deleteProduct",
                "OPTIONS /api/v1/products/{id}", "productItemOptions"));
    }

    @Test
    void beanValidationConstraintsBecomeSchemaKeywords() {
        JsonNode request = doc.at("/components/schemas/ProductRequest");

        assertThat(request.path("required")).extracting(JsonNode::asText)
                .containsExactlyInAnyOrder("sku", "name", "category", "price", "stockQuantity", "status");
        assertThat(request.at("/properties/sku/pattern").asText()).isEqualTo("^[A-Z]{3}-\\d{4,6}$");
        assertThat(request.at("/properties/name/maxLength").asInt()).isEqualTo(100);
        assertThat(request.at("/properties/price/minimum").asDouble()).isEqualTo(0.01);
        assertThat(request.at("/properties/category/enum")).extracting(JsonNode::asText)
                .containsExactly("ELECTRONICS", "BOOKS", "CLOTHING", "HOME", "SPORTS", "TOYS");
        assertThat(doc.at("/components/schemas/ProductPatchRequest").has("required")).isFalse();
    }

    @Test
    void parametersHeadersAndErrorResponsesAreDocumented() {
        JsonNode list = doc.at("/paths/~1api~1v1~1products/get");
        assertThat(list.path("parameters")).extracting(p -> p.path("name").asText())
                .contains("category", "status", "minPrice", "maxPrice", "page", "size", "sort", "direction");

        JsonNode getOne = doc.at("/paths/~1api~1v1~1products~1{id}/get");
        assertThat(getOne.at("/responses/200/headers/ETag").isMissingNode()).isFalse();
        assertThat(getOne.at("/responses/404/content").has("application/problem+json")).isTrue();

        JsonNode patch = doc.at("/paths/~1api~1v1~1products~1{id}/patch");
        assertThat(patch.at("/requestBody/content").has("application/merge-patch+json")).isTrue();
        assertThat(patch.path("responses").has("412")).isTrue();

        JsonNode create = doc.at("/paths/~1api~1v1~1products/post");
        assertThat(create.at("/responses/201/headers").has("Location")).isTrue();
    }

    @Test
    void theYamlFormTheGroupAndSwaggerUiAreServed() throws Exception {
        String yaml = mvc.perform(get("/v3/api-docs.yaml")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(yaml).startsWith("openapi: 3.1");

        mvc.perform(get("/v3/api-docs/products")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
