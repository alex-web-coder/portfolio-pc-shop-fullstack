package com.alexwebcoder.pcshop.common;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Text in both shop languages.")
public record LocalizedText(
        @Schema(description = "German text", example = "Grafikkarten") String de,
        @Schema(description = "English text", example = "Graphics cards") String en) {
}
