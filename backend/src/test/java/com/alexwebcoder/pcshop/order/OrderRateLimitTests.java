package com.alexwebcoder.pcshop.order;

import static com.alexwebcoder.pcshop.order.OrderRequests.catalogLine;
import static com.alexwebcoder.pcshop.order.OrderRequests.order;
import static org.assertj.core.api.Assertions.assertThat;

import com.alexwebcoder.pcshop.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest(properties = "shop.rate-limit.orders-per-minute=2")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OrderRateLimitTests {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void rejectsOrdersOverTheLimitWithRetryAfter() {
        assertThat(placeOrder()).hasStatus(HttpStatus.CREATED);
        assertThat(placeOrder()).hasStatus(HttpStatus.CREATED);

        assertThat(placeOrder())
                .hasStatus(HttpStatus.TOO_MANY_REQUESTS)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .containsHeader(HttpHeaders.RETRY_AFTER);
    }

    private MvcTestResult placeOrder() {
        return mvc.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(order(catalogLine("gpu-1", 79900, 1)))
                .exchange();
    }
}
