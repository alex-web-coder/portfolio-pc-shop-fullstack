package com.alexwebcoder.pcshop.order;

import com.alexwebcoder.pcshop.order.dto.OrderResponse;
import com.alexwebcoder.pcshop.order.dto.PlaceOrderRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Orders", description = "Placing orders.")
class OrderController {

    private final OrderService orderService;

    OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Place an order",
            description = """
                    Stores the order and returns it with its order number and timestamp.

                    The server does not trust prices from the browser:
                    - For catalog products, name, price and specs are taken from the catalog; \
                    the values in the request are ignored.
                    - Lines whose productId starts with `config-` are PCs built in the configurator. \
                    They only exist in the browser, so their snapshot is accepted as sent.
                    - Subtotal, shipping and total are calculated by the server: shipping is 4.99 €, \
                    free from 100 €. The totals in the request are ignored.

                    Demo: the email `fehler@beispiel.de` makes the order fail with a 500 on purpose, \
                    and nothing is stored.

                    Order creation is rate-limited for the whole application.""")
    @ApiResponse(responseCode = "201", description = "The order was stored. The body is the placed order.")
    @ApiResponse(responseCode = "400", description = "Invalid input: a field failed validation (listed in "
            + "`errors`), a product does not exist or is not available.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "413", description = "The request body is larger than 64 KB.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Too many orders in the last minute. Retry after the "
            + "number of seconds in the Retry-After header.",
            headers = @Header(name = "Retry-After", description = "Seconds to wait before retrying",
                    schema = @Schema(type = "integer")),
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "The demo failure for fehler@beispiel.de, or an unexpected "
            + "server error. Nothing is stored and the body contains no details.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    OrderResponse placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        return orderService.placeOrder(request);
    }
}
