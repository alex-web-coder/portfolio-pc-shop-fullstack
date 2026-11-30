package com.alexwebcoder.pcshop.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.alexwebcoder.pcshop.TestcontainersConfiguration;
import com.alexwebcoder.pcshop.catalog.CatalogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class UnexpectedErrorTests {

    private static final String INTERNAL_MESSAGE = "connection to db-internal.example:5432 refused";

    @Autowired
    private MockMvcTester mvc;

    // The only way to force a real failure inside an otherwise healthy application.
    @MockitoBean
    private CatalogService catalogService;

    @Test
    void returnsGenericProblemWithoutInternalDetails() {
        given(catalogService.findCategories()).willThrow(new IllegalStateException(INTERNAL_MESSAGE));

        assertThat(mvc.get().uri("/api/categories"))
                .hasStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyText()
                .doesNotContain(INTERNAL_MESSAGE)
                .doesNotContain("IllegalStateException")
                .doesNotContain("trace")
                .doesNotContain("at com.");
    }
}
