package com.alexwebcoder.pcshop.chat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "One message of the conversation so far.")
public record ChatMessageDto(
        @Schema(description = "Who wrote the message", allowableValues = {"user", "assistant"}, example = "user")
        @NotNull @Pattern(regexp = "user|assistant") String role,

        @Schema(description = "Message text", example = "Which graphics cards under 800 euros are in stock?")
        @NotBlank @Size(max = 4000) String content) {

    public boolean fromUser() {
        return "user".equals(role);
    }
}
