package com.alexwebcoder.pcshop.order.dto;

import com.alexwebcoder.pcshop.common.LocalizedText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "A spec of an ordered item, as shown on the order confirmation.")
public record OrderLineSpecDto(
        @Schema(description = "Spec key", example = "vram")
        @NotBlank @Size(max = 64) String key,

        @Schema(description = "Display label of the spec")
        @NotNull @Valid LocalizedText label,

        @Schema(description = "Spec value, formatted for display", example = "12 GB")
        @NotBlank @Size(max = 200) String value) {
}
