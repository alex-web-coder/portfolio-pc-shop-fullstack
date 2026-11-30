package com.alexwebcoder.pcshop.order.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * An order as the checkout sends it. The totals are part of the frontend's
 * {@code Order} shape, so they are accepted, but the server never trusts them.
 */
@Schema(description = "An order to place.")
public record PlaceOrderRequest(
        @Schema(description = "Ordered items, 1 to 50")
        @NotNull @Size(min = 1, max = 50) List<@NotNull @Valid OrderLineDto> lines,

        @Schema(description = "Subtotal as calculated by the client. Ignored, the server calculates its own.",
                example = "79900")
        Integer subtotalCents,

        @Schema(description = "Shipping as calculated by the client. Ignored, the server calculates its own.",
                example = "0")
        Integer shippingCents,

        @Schema(description = "Total as calculated by the client. Ignored, the server calculates its own.",
                example = "79900")
        Integer totalCents,

        @NotNull @Valid ContactDto contact,

        @NotNull @Valid ShippingAddressDto shippingAddress,

        @Schema(description = "Payment method", example = "card", allowableValues = {"card", "paypal", "invoice"})
        @NotNull @Pattern(regexp = "^(card|paypal|invoice)$") String paymentMethod) {
}
