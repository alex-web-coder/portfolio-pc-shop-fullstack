package com.alexwebcoder.pcshop.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Who placed the order.")
public record ContactDto(
        @Schema(description = "Full name", example = "Max Mustermann")
        @NotBlank @Size(max = 200) String fullName,

        @Schema(description = "Email address. fehler@beispiel.de triggers the demo failure.",
                example = "max.mustermann@beispiel.de")
        @NotBlank @Email @Size(max = 254) String email) {
}
