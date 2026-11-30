package com.alexwebcoder.pcshop.catalog.dto;

import com.alexwebcoder.pcshop.common.LocalizedText;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "One technical spec of a product.")
public record ProductSpecResponse(
        @Schema(description = "Spec key, the same across all products that have it", example = "vram")
        String key,

        @Schema(description = "Display label of the spec")
        LocalizedText label,

        @Schema(description = "Spec value, already formatted for display", example = "12 GB")
        String value) {
}
