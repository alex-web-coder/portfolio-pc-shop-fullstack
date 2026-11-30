package com.alexwebcoder.pcshop.order.dto;

import java.util.List;

import com.alexwebcoder.pcshop.common.LocalizedText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "One ordered item: a catalog product or a configured PC. "
        + "For catalog products the server replaces name, price and specs with its own data.")
public record OrderLineDto(
        @Schema(description = "Catalog product id, or a config-… id for a PC built in the configurator",
                example = "gpu-1")
        @NotNull @Pattern(regexp = "^[a-z0-9-]{1,64}$") String productId,

        @Schema(description = "Product name")
        @NotNull @Valid LocalizedText name,

        @Schema(description = "Unit price in euro cents", example = "79900")
        // Caps a configured PC's client-side price, which is the only price taken from the request.
        @Positive @Max(1_000_000) int priceCents,

        @Schema(description = "Quantity, as limited by the cart", example = "1")
        @Min(1) @Max(10) int quantity,

        @Schema(description = "Specs shown on the confirmation, e.g. the components of a configured PC")
        @NotNull @Size(max = 20) List<@NotNull @Valid OrderLineSpecDto> specs) {
}
