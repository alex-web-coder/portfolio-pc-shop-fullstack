package com.alexwebcoder.pcshop.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Where the order is shipped to.")
public record ShippingAddressDto(
        @Schema(description = "Street and house number", example = "Musterstraße 12")
        @NotBlank @Size(max = 200) String street,

        @Schema(description = "Postal code, 4 or 5 digits", example = "10115")
        @NotNull @Pattern(regexp = "^\\d{4,5}$") String postalCode,

        @Schema(description = "City", example = "Berlin")
        @NotBlank @Size(max = 200) String city,

        @Schema(description = "Country code: de, at or ch", example = "de", allowableValues = {"de", "at", "ch"})
        @NotNull @Pattern(regexp = "^(de|at|ch)$") String country) {
}
