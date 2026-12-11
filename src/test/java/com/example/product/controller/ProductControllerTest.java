package com.example.product.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.product.TestData;
import com.example.product.dto.PageResponse;
import com.example.product.dto.ProductPatchRequest;
import com.example.product.dto.ProductRequest;
import com.example.product.entity.Category;
import com.example.product.entity.ProductStatus;
import com.example.product.exception.DuplicateSkuException;
import com.example.product.exception.PreconditionFailedException;
import com.example.product.exception.ProductNotFoundException;
import com.example.product.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Web-layer slice test: {@link WebMvcTest} starts only Spring MVC (controller, advice, Jackson, validation),
 * and {@link MockitoBean} replaces the service with a Mockito mock.
 */
@WebMvcTest(ProductController.class)
class ProductControllerTest {

    private static final String BASE = "/api/v1/products";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @MockitoBean
    private ProductService service;

    private String body(Object value) throws Exception {
        return json.writeValueAsString(value);
    }

    // ---------- GET collection ----------

    @Test
    void listPassesEveryFilterToTheService() throws Exception {
        given(service.search(Category.BOOKS, ProductStatus.ACTIVE, new BigDecimal("10.00"), new BigDecimal("40"),
                0, 5, "price", "desc"))
                .willReturn(new PageResponse<>(List.of(TestData.response(3, 0)), 0, 5, 1, 1));

        mvc.perform(get(BASE).param("category", "BOOKS").param("status", "ACTIVE").param("minPrice", "10.00")
                        .param("maxPrice", "40").param("size", "5").param("sort", "price").param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].sku").value("KEY-7001"))
                .andExpect(jsonPath("$.content[0].etag").doesNotExist())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void listRejectsInvalidParametersWith400() throws Exception {
        mvc.perform(get(BASE).param("page", "-1").param("direction", "up").param("minPrice", "-5"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.page").exists())
                .andExpect(jsonPath("$.errors.direction").exists())
                .andExpect(jsonPath("$.errors.minPrice").exists());
        then(service).shouldHaveNoInteractions();
    }

    @Test
    void listMapsServiceArgumentErrorsTo400() throws Exception {
        given(service.search(any(), any(), any(), any(), eq(0), eq(20), eq("id"), eq("asc")))
                .willThrow(new IllegalArgumentException("minPrice must not be greater than maxPrice"));

        mvc.perform(get(BASE).param("minPrice", "50").param("maxPrice", "10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("minPrice must not be greater than maxPrice"));
    }

    // ---------- POST ----------

    @Test
    void createReturns201WithLocationAndEtag() throws Exception {
        given(service.create(TestData.request())).willReturn(TestData.response(11, 0));

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body(TestData.request())))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/products/11")))
                .andExpect(header().string("ETag", "\"0\""))
                .andExpect(jsonPath("$.id").value(11));
    }

    @Test
    void createRejectsAnInvalidBody() throws Exception {
        ProductRequest bad = new ProductRequest("bad-sku", " ", null, null, new BigDecimal("0"), -1, null);

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.sku").exists())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.category").exists())
                .andExpect(jsonPath("$.errors.price").exists())
                .andExpect(jsonPath("$.errors.stockQuantity").exists())
                .andExpect(jsonPath("$.errors.status").exists());
        then(service).shouldHaveNoInteractions();
    }

    @Test
    void createReturns409ForADuplicateSku() throws Exception {
        given(service.create(any())).willThrow(new DuplicateSkuException("KEY-7001"));

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body(TestData.request())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate SKU"));
    }

    @Test
    void createRejectsAnUnknownEnumValue() throws Exception {
        String json = body(TestData.request()).replace("ELECTRONICS", "FOOD");

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest());
    }

    // ---------- GET / HEAD item ----------

    @Test
    void getReturnsTheProductWithAnEtag() throws Exception {
        given(service.findById(1L)).willReturn(TestData.response(1, 4));

        mvc.perform(get(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"4\""))
                .andExpect(jsonPath("$.name").value("Mechanical Keyboard"))
                .andExpect(jsonPath("$.price").value(89.00));
    }

    @Test
    void getReturns304ForAMatchingIfNoneMatch() throws Exception {
        given(service.findById(1L)).willReturn(TestData.response(1, 4));

        mvc.perform(get(BASE + "/1").header("If-None-Match", "\"4\"")).andExpect(status().isNotModified());
    }

    @Test
    void getReturns404AsProblemDetail() throws Exception {
        given(service.findById(77L)).willThrow(new ProductNotFoundException(77L));

        mvc.perform(get(BASE + "/77"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://example.com/problems/not-found"))
                .andExpect(jsonPath("$.detail").value("No product with id 77"));
    }

    @Test
    void headReturnsTheEtagWithoutABody() throws Exception {
        given(service.findById(1L)).willReturn(TestData.response(1, 1));

        mvc.perform(head(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"1\""))
                .andExpect(content().string(""));
    }

    // ---------- PUT / PATCH ----------

    @Test
    void putReplacesAndForwardsIfMatch() throws Exception {
        given(service.replace(1L, TestData.request(), "\"0\"")).willReturn(TestData.response(1, 1));

        mvc.perform(put(BASE + "/1").header("If-Match", "\"0\"").contentType(MediaType.APPLICATION_JSON)
                        .content(body(TestData.request())))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"1\""));
    }

    @Test
    void putReturns412ForAStaleEtag() throws Exception {
        given(service.replace(eq(1L), any(), eq("\"0\""))).willThrow(new PreconditionFailedException("\"0\"", "\"1\""));

        mvc.perform(put(BASE + "/1").header("If-Match", "\"0\"").contentType(MediaType.APPLICATION_JSON)
                        .content(body(TestData.request())))
                .andExpect(status().isPreconditionFailed());
    }

    @Test
    void patchAcceptsJsonMergePatch() throws Exception {
        ProductPatchRequest expected = new ProductPatchRequest(null, null, null, null, new BigDecimal("79.5"), null,
                null);
        given(service.patch(eq(1L), eq(expected), isNull())).willReturn(TestData.response(1, 1));

        mvc.perform(patch(BASE + "/1").contentType("application/merge-patch+json").content("{\"price\":79.5}"))
                .andExpect(status().isOk());
        then(service).should().patch(1L, expected, null);
    }

    @Test
    void patchValidatesOnlyTheFieldsThatAreSent() throws Exception {
        mvc.perform(patch(BASE + "/1").contentType(MediaType.APPLICATION_JSON).content("{\"stockQuantity\":-3}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.stockQuantity").exists());
        then(service).shouldHaveNoInteractions();
    }

    // ---------- DELETE / OPTIONS / 405 ----------

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete(BASE + "/2")).andExpect(status().isNoContent());
        then(service).should().delete(2L);
    }

    @Test
    void deleteReturns404ForAnUnknownId() throws Exception {
        willThrow(new ProductNotFoundException(2L)).given(service).delete(2L);

        mvc.perform(delete(BASE + "/2")).andExpect(status().isNotFound());
    }

    @Test
    void optionsListsTheSupportedMethods() throws Exception {
        mvc.perform(options(BASE)).andExpect(status().isOk())
                .andExpect(header().string("Allow", containsString("POST")));
        mvc.perform(options(BASE + "/1")).andExpect(status().isOk())
                .andExpect(header().string("Allow", containsString("PUT")))
                .andExpect(header().string("Allow", containsString("PATCH")));
    }

    @Test
    void anUnsupportedMethodReturns405() throws Exception {
        mvc.perform(put(BASE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed());
    }
}
