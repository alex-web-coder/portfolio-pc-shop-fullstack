package com.alexwebcoder.pcshop.catalog.dto;

import java.util.List;

import com.alexwebcoder.pcshop.common.LocalizedText;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A product of the catalog.")
public record ProductResponse(
        @Schema(description = "Product id", example = "gpu-1")
        String id,

        @Schema(description = "Slug of the product's category", example = "graphics-cards")
        String categorySlug,

        @Schema(description = "Product name")
        LocalizedText name,

        @Schema(description = "Short product description")
        LocalizedText description,

        @Schema(description = "Manufacturer", example = "MSI")
        String manufacturer,

        @Schema(description = "Price in euro cents", example = "79900")
        int priceCents,

        @Schema(description = "Image path relative to the frontend's base URL. Omitted when there is none.",
                example = "images/products/gpu-1.png")
        String imageUrl,

        @Schema(description = "Whether the product can be ordered", example = "true")
        boolean available,

        @Schema(description = "Technical specs, in display order")
        List<ProductSpecResponse> specs) {
}
