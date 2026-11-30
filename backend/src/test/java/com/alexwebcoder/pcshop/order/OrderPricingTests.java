package com.alexwebcoder.pcshop.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.alexwebcoder.pcshop.common.LocalizedText;
import com.alexwebcoder.pcshop.order.dto.OrderLineDto;
import org.junit.jupiter.api.Test;

class OrderPricingTests {

    @Test
    void sumsPriceTimesQuantityOverAllLines() {
        OrderPricing.Totals totals = OrderPricing.calculate(List.of(line(2500, 2), line(1000, 3)));

        assertThat(totals.subtotalCents()).isEqualTo(8000);
    }

    @Test
    void chargesTheFlatRateBelowTheFreeShippingThreshold() {
        assertThat(OrderPricing.shippingCents(9999)).isEqualTo(OrderPricing.FLAT_SHIPPING_CENTS);
    }

    @Test
    void shipsForFreeAtTheThreshold() {
        assertThat(OrderPricing.shippingCents(OrderPricing.FREE_SHIPPING_THRESHOLD_CENTS)).isZero();
    }

    @Test
    void chargesNoShippingForAnEmptySubtotal() {
        assertThat(OrderPricing.shippingCents(0)).isZero();
    }

    @Test
    void addsShippingToTheTotal() {
        OrderPricing.Totals totals = OrderPricing.calculate(List.of(line(3900, 1)));

        assertThat(totals.shippingCents()).isEqualTo(499);
        assertThat(totals.totalCents()).isEqualTo(4399);
    }

    private static OrderLineDto line(int priceCents, int quantity) {
        return new OrderLineDto("gpu-1", new LocalizedText("Name", "Name"), priceCents, quantity, List.of());
    }
}
