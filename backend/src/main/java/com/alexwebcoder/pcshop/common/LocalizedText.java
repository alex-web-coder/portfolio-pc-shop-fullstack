package com.alexwebcoder.pcshop.common;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Text in both shop languages. The size limits only apply where it is part of a request. */
@Schema(description = "Text in both shop languages.")
public record LocalizedText(
        @Schema(description = "German text", example = "Grafikkarten")
        @NotBlank @Size(max = 200) String de,

        @Schema(description = "English text", example = "Graphics cards")
        @NotBlank @Size(max = 200) String en) {
}
