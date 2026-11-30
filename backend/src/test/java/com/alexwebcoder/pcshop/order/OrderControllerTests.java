package com.alexwebcoder.pcshop.order;

import static com.alexwebcoder.pcshop.order.OrderRequests.catalogLine;
import static com.alexwebcoder.pcshop.order.OrderRequests.configurationLine;
import static com.alexwebcoder.pcshop.order.OrderRequests.order;
import static com.alexwebcoder.pcshop.order.OrderRequests.orderWithEmail;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

import com.alexwebcoder.pcshop.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

// Every placed order uses up one token of the global rate limit (20 per minute),
// shared by all test classes with this configuration. Keep that in mind when adding tests.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OrderControllerTests {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void placesOrderAndStoresItWithItsLines() {
        MvcTestResult result = post(order(catalogLine("gpu-1", 79900, 2), catalogLine("cooler-3", 3900, 1)));

        assertThat(result).hasStatus(HttpStatus.CREATED);
        String id = orderId(result);
        assertThat(id).matches("DEMO-\\d{6}");
        assertThat(result).bodyJson().extractingPath("$.createdAt").asString().endsWith("Z");
        assertThat(jdbc.sql("select total_cents from orders where id = ?").param(id).query(Integer.class).single())
                .isEqualTo(2 * 79900 + 3900);
        assertThat(jdbc.sql("select count(*) from order_line where order_id = ?").param(id).query(Integer.class).single())
                .isEqualTo(2);
    }

    @Test
    void ignoresTamperedPriceAndUsesTheCatalogPrice() {
        MvcTestResult result = post(order(catalogLine("gpu-1", 1, 1)));

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).bodyJson().extractingPath("$.lines[0].priceCents").isEqualTo(79900);
        assertThat(jdbc.sql("select price_cents from order_line where order_id = ?")
                .param(orderId(result)).query(Integer.class).single())
                .isEqualTo(79900);
    }

    @Test
    void takesNameAndSpecsFromTheCatalog() {
        MvcTestResult result = post(order(catalogLine("gpu-1", 79900, 1)));

        assertThat(result).bodyJson().extractingPath("$.lines[0].name.en").isEqualTo("GeForce RTX 4070 SUPER 12 GB");
        assertThat(result).bodyJson().extractingPath("$.lines[0].specs[1].key").isEqualTo("vram");
    }

    @Test
    void chargesFlatShippingBelowTheFreeShippingThreshold() {
        MvcTestResult result = post(order(catalogLine("cooler-3", 3900, 1)));

        assertThat(result).hasStatus(HttpStatus.CREATED);
        totals(result, 3900, 499, 4399);
    }

    @Test
    void shipsForFreeFromTheThreshold() {
        MvcTestResult result = post(order(catalogLine("gpu-1", 79900, 1)));

        assertThat(result).hasStatus(HttpStatus.CREATED);
        totals(result, 79900, 0, 79900);
    }

    @Test
    void acceptsAConfigurationLineAsSent() {
        MvcTestResult result = post(order(configurationLine("config-m3x9k2-4fz1", 149900)));

        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(result).bodyJson().extractingPath("$.lines[0].priceCents").isEqualTo(149900);
        assertThat(result).bodyJson().extractingPath("$.lines[0].specs[0].value").isEqualTo("Ryzen 7 7800X3D");
    }

    @Test
    void rejectsUnknownProduct() {
        assertThat(post(order(catalogLine("gpu-999", 79900, 1))))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void rejectsUnavailableProduct() {
        assertThat(post(order(catalogLine("case-1", 8900, 1)))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void rejectsInvalidFieldsAndNamesThem() {
        String request = orderWithEmail("not-an-email", catalogLine("gpu-1", 79900, 11))
                .replace("\"10115\"", "\"1\"");

        assertThat(post(request))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors[*].field").asArray()
                .containsExactlyInAnyOrder("contact.email", "lines[0].quantity", "shippingAddress.postalCode");
    }

    @Test
    void explainsValidationErrorsInEnglishWhateverTheBrowserLanguage() {
        assertThat(mvc.post().uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Accept-Language", "de-DE")
                .content(orderWithEmail("not-an-email", catalogLine("gpu-1", 79900, 1))))
                .bodyJson().extractingPath("$.errors[0].message").isEqualTo("must be a well-formed email address");
    }

    @Test
    void rejectsAnEmptyOrder() {
        assertThat(post(order()))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors[0].field").isEqualTo("lines");
    }

    @Test
    void failsOnPurposeForTheDemoEmailAndStoresNothing() {
        int ordersBefore = countOrders();

        assertThat(post(orderWithEmail("Fehler@Beispiel.de", catalogLine("gpu-1", 79900, 1))))
                .hasStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                .bodyJson().extractingPath("$.title").isEqualTo("Simulated order failure");
        assertThat(countOrders()).isEqualTo(ordersBefore);
    }

    private MvcTestResult post(String body) {
        return mvc.post().uri("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private static String orderId(MvcTestResult result) {
        try {
            return JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");
        } catch (UnsupportedEncodingException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void totals(MvcTestResult result, int subtotal, int shipping, int total) {
        assertThat(result).bodyJson().extractingPath("$.subtotalCents").isEqualTo(subtotal);
        assertThat(result).bodyJson().extractingPath("$.shippingCents").isEqualTo(shipping);
        assertThat(result).bodyJson().extractingPath("$.totalCents").isEqualTo(total);
    }

    private int countOrders() {
        return jdbc.sql("select count(*) from orders").query(Integer.class).single();
    }
}
