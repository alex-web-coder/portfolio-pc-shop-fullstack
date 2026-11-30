package com.alexwebcoder.pcshop.order;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.alexwebcoder.pcshop.catalog.CatalogService;
import com.alexwebcoder.pcshop.catalog.dto.ProductResponse;
import com.alexwebcoder.pcshop.common.InvalidOrderException;
import com.alexwebcoder.pcshop.common.SimulatedOrderFailureException;
import com.alexwebcoder.pcshop.order.dto.OrderLineDto;
import com.alexwebcoder.pcshop.order.dto.OrderLineSpecDto;
import com.alexwebcoder.pcshop.order.dto.OrderResponse;
import com.alexwebcoder.pcshop.order.dto.PlaceOrderRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private static final String ORDER_ID_PREFIX = "DEMO-";
    private static final String CONFIGURATION_ID_PREFIX = "config-";

    private final OrderRepository orderRepository;
    private final CatalogService catalogService;
    private final OrderMapper mapper;
    private final OrderRateLimiter rateLimiter;
    private final DemoProperties demoProperties;

    OrderService(OrderRepository orderRepository, CatalogService catalogService, OrderMapper mapper,
            OrderRateLimiter rateLimiter, DemoProperties demoProperties) {
        this.orderRepository = orderRepository;
        this.catalogService = catalogService;
        this.mapper = mapper;
        this.rateLimiter = rateLimiter;
        this.demoProperties = demoProperties;
    }

    /**
     * Places an order with prices from the catalog and totals calculated here: the
     * browser is not a trust boundary, so its prices and totals are never used.
     */
    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest request) {
        rateLimiter.acquire();
        if (isDemoFailure(request.contact().email())) {
            throw new SimulatedOrderFailureException();
        }

        List<OrderLineDto> lines = priceLines(request.lines());
        OrderPricing.Totals totals = OrderPricing.calculate(lines);

        Order order = new Order(ORDER_ID_PREFIX + orderRepository.nextOrderNumber(),
                // Millisecond precision, like the JavaScript timestamps the frontend used so far.
                Instant.now().truncatedTo(ChronoUnit.MILLIS));
        order.setContact(request.contact().fullName(), request.contact().email());
        order.setShippingAddress(request.shippingAddress().street(), request.shippingAddress().postalCode(),
                request.shippingAddress().city(), request.shippingAddress().country());
        order.setPaymentMethod(request.paymentMethod());
        order.setTotals(totals.subtotalCents(), totals.shippingCents(), totals.totalCents());
        for (int position = 0; position < lines.size(); position++) {
            order.addLine(mapper.toLine(position, lines.get(position)));
        }

        warnIfClientTotalsDiffer(order.getId(), request, totals);
        return mapper.toResponse(orderRepository.save(order));
    }

    private boolean isDemoFailure(String email) {
        String failingEmail = demoProperties.failingOrderEmail();
        return StringUtils.hasText(failingEmail) && failingEmail.equalsIgnoreCase(email);
    }

    /** Replaces each catalog line's name, price and specs with the catalog's current data. */
    private List<OrderLineDto> priceLines(List<OrderLineDto> requestedLines) {
        List<String> productIds = requestedLines.stream()
                .map(OrderLineDto::productId)
                .filter(id -> !isConfiguration(id))
                .toList();
        Map<String, ProductResponse> products = catalogService.findProductsByIds(productIds).stream()
                .collect(Collectors.toMap(ProductResponse::id, Function.identity()));

        List<OrderLineDto> priced = new ArrayList<>();
        for (OrderLineDto line : requestedLines) {
            priced.add(isConfiguration(line.productId())
                    ? checkConfiguration(line)
                    : catalogLine(line, products.get(line.productId())));
        }
        return priced;
    }

    // Configured PCs live only in the browser, so their snapshot is taken as sent.
    // Known stage-1 limitation: their price can only be verified once the
    // configurator and its compatibility rules move to the server.
    private OrderLineDto checkConfiguration(OrderLineDto line) {
        if (line.specs().isEmpty()) {
            throw new InvalidOrderException("Configuration " + line.productId() + " has no components.");
        }
        return line;
    }

    private OrderLineDto catalogLine(OrderLineDto line, ProductResponse product) {
        if (product == null) {
            throw new InvalidOrderException("Product " + line.productId() + " does not exist.");
        }
        if (!product.available()) {
            throw new InvalidOrderException("Product " + line.productId() + " is not available.");
        }
        List<OrderLineSpecDto> specs = product.specs().stream()
                .map(spec -> new OrderLineSpecDto(spec.key(), spec.label(), spec.value()))
                .toList();
        return new OrderLineDto(product.id(), product.name(), product.priceCents(), line.quantity(), specs);
    }

    private void warnIfClientTotalsDiffer(String orderId, PlaceOrderRequest request, OrderPricing.Totals totals) {
        boolean differ = !Objects.equals(request.subtotalCents(), totals.subtotalCents())
                || !Objects.equals(request.shippingCents(), totals.shippingCents())
                || !Objects.equals(request.totalCents(), totals.totalCents());
        if (differ) {
            log.warn("Order {}: client sent total {} but the server calculated {}",
                    orderId, request.totalCents(), totals.totalCents());
        }
    }

    private static boolean isConfiguration(String productId) {
        return productId.startsWith(CONFIGURATION_ID_PREFIX);
    }
}
