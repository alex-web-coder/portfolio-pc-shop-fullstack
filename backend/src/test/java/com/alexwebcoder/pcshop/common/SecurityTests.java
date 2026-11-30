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

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SecurityTests {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void deniesWriteMethodsOnTheCatalog() {
        assertThat(mvc.delete().uri("/api/products/gpu-1")).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(mvc.put().uri("/api/products/gpu-1")).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(mvc.post().uri("/api/categories")).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void deniesActuatorEndpointsOtherThanHealth() {
        assertThat(mvc.get().uri("/actuator/env")).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void deniesPathsThatAreNotListed() {
        assertThat(mvc.get().uri("/api/orders")).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(mvc.get().uri("/api/products/gpu-1/specs")).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void doesNotCreateSessions() {
        assertThat(mvc.get().uri("/api/categories")).doesNotContainHeader("Set-Cookie");
    }
}
