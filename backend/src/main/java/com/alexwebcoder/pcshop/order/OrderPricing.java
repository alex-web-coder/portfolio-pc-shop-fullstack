package com.alexwebcoder.pcshop.order;

import java.util.List;

import com.alexwebcoder.pcshop.order.dto.OrderLineDto;

/** The shop's totals and shipping rule, the same as {@code order.service.ts} in the frontend. */
final class OrderPricing {

    static final int FLAT_SHIPPING_CENTS = 499;
    static final int FREE_SHIPPING_THRESHOLD_CENTS = 10_000;

    record Totals(int subtotalCents, int shippingCents, int totalCents) {
    }

    private OrderPricing() {
    }

    static Totals calculate(List<OrderLineDto> lines) {
        int subtotal = lines.stream().mapToInt(line -> line.priceCents() * line.quantity()).sum();
        int shipping = shippingCents(subtotal);
        return new Totals(subtotal, shipping, subtotal + shipping);
    }

    static int shippingCents(int subtotalCents) {
        if (subtotalCents == 0) {
            return 0;
        }
        return subtotalCents >= FREE_SHIPPING_THRESHOLD_CENTS ? 0 : FLAT_SHIPPING_CENTS;
    }
}
