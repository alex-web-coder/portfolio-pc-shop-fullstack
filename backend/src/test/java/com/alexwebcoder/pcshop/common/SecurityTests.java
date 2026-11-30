package com.alexwebcoder.pcshop.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.alexwebcoder.pcshop.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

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
    void rejectsOversizedFieldsAsBadRequest() {
        String request = OrderRequestBodies.withFullName("x".repeat(201));

        assertThat(postOrder(request))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors[0].field").isEqualTo("contact.fullName");
    }

    @Test
    void rejectsBodiesOver64KilobytesAsContentTooLarge() {
        String request = OrderRequestBodies.withFullName("x".repeat(70 * 1024));

        assertThat(postOrder(request)).hasStatus(HttpStatus.CONTENT_TOO_LARGE);
    }

    @Test
    void doesNotCreateSessions() {
        assertThat(mvc.get().uri("/api/categories")).doesNotContainHeader("Set-Cookie");
    }

    private MvcTestResult postOrder(String body) {
        return mvc.post().uri("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private static final class OrderRequestBodies {

        static String withFullName(String fullName) {
            return """
                    {"lines": [{"productId": "gpu-1", "name": {"de": "Name", "en": "Name"},
                                "priceCents": 79900, "quantity": 1, "specs": []}],
                     "contact": {"fullName": "%s", "email": "max.mustermann@beispiel.de"},
                     "shippingAddress": {"street": "Musterstraße 12", "postalCode": "10115", "city": "Berlin", "country": "de"},
                     "paymentMethod": "card"}
                    """.formatted(fullName);
        }
    }
}
