package com.alexwebcoder.pcshop.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.alexwebcoder.pcshop.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Uses the stand-in {@code static/index.html} from the test resources instead of a real Angular build. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SiteTests {

    private static final String SITE_MARKER = "Stand-in for the Angular build";

    @Autowired
    private MockMvcTester mvc;

    // Spring Boot's welcome page answers "/" with a forward, which MockMvc reports but doesn't follow.
    @Test
    void servesTheSiteAtTheRoot() {
        assertThat(mvc.get().uri("/")).hasStatusOk().hasForwardedUrl("index.html");
    }

    @Test
    void servesTheSiteForClientRoutesOpenedDirectly() {
        assertThat(mvc.get().uri("/components/graphics-cards/gpu-1")).hasStatusOk().bodyText().contains(SITE_MARKER);
    }

    @Test
    void returnsNotFoundForMissingFiles() {
        assertThat(mvc.get().uri("/chunk-missing.js")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void keepsUnknownApiPathsClosed() {
        assertThat(mvc.get().uri("/api/unknown")).hasStatus(HttpStatus.FORBIDDEN);
    }
}
