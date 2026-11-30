package com.alexwebcoder.pcshop.catalog.dto;

import com.alexwebcoder.pcshop.common.LocalizedText;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A product category of the shop.")
public record CategoryResponse(
        @Schema(description = "Category id", example = "cat-1")
        String id,

        @Schema(description = "URL-friendly name, used to filter products", example = "graphics-cards")
        String slug,

        @Schema(description = "Display name")
        LocalizedText name,

        @Schema(description = "Spec key that the category's product list offers as an extra filter. "
                + "Omitted when the category has none.", example = "vram")
        String filterSpecKey,

        @Schema(description = "Image path relative to the frontend's base URL. Omitted when there is none.",
                example = "images/categories/graphics-cards.png")
        String imageUrl) {
}
