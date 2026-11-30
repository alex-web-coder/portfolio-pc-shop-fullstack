package com.alexwebcoder.pcshop.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import com.alexwebcoder.pcshop.TestcontainersConfiguration;
import org.json.JSONException;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CatalogControllerTests {

    @Autowired
    private MockMvcTester mvc;

    // The contract files are generated from the frontend's mock data by
    // tools/export-mock-catalog.ts. STRICT mode means the same array order,
    // no extra fields and no null where the mock omitted a field.
    @Test
    void returnsCategoriesExactlyAsTheMockApiDid() throws IOException, JSONException {
        JSONAssert.assertEquals(contract("categories.json"), body("/api/categories"), JSONCompareMode.STRICT);
    }

    @Test
    void returnsProductsExactlyAsTheMockApiDid() throws IOException, JSONException {
        JSONAssert.assertEquals(contract("products.json"), body("/api/products"), JSONCompareMode.STRICT);
    }

    @Test
    void filtersProductsByCategorySlug() {
        assertThat(mvc.get().uri("/api/products").param("categorySlug", "coolers"))
                .hasStatusOk()
                .bodyJson().extractingPath("$[*].categorySlug").asArray()
                .hasSize(4)
                .containsOnly("coolers");
    }

    @Test
    void returnsEmptyListForUnknownCategorySlug() {
        assertThat(mvc.get().uri("/api/products").param("categorySlug", "no-such-category"))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("[]");
    }

    @Test
    void returnsSingleProductById() {
        assertThat(mvc.get().uri("/api/products/gpu-1"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.id").isEqualTo("gpu-1");
    }

    @Test
    void returnsNotFoundProblemForUnknownProductId() {
        assertThat(mvc.get().uri("/api/products/gpu-999"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.status").isEqualTo(404);
    }

    private String body(String uri) throws IOException {
        return mvc.get().uri(uri).exchange().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static String contract(String fileName) throws IOException {
        return new ClassPathResource("contract/" + fileName).getContentAsString(StandardCharsets.UTF_8);
    }
}
