package com.alexwebcoder.pcshop.order.dto;

import java.time.Instant;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A placed order, with the prices and totals calculated by the server.")
public record OrderResponse(
        @Schema(description = "Order number", example = "DEMO-100000")
        String id,

        @Schema(description = "When the order was placed, in UTC", example = "2026-12-01T10:15:30.123Z")
        Instant createdAt,

        @Schema(description = "Ordered items with the prices that were charged")
        List<OrderLineDto> lines,

        @Schema(description = "Sum of price × quantity over all lines, in euro cents", example = "79900")
        int subtotalCents,

        @Schema(description = "Shipping in euro cents: 499, free from 10,000", example = "0")
        int shippingCents,

        @Schema(description = "Subtotal plus shipping, in euro cents", example = "79900")
        int totalCents,

        ContactDto contact,

        ShippingAddressDto shippingAddress,

        @Schema(description = "Payment method", example = "card")
        String paymentMethod) {
}
