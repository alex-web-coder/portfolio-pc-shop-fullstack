package com.alexwebcoder.pcshop.chat.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * The conversation so far, oldest message first. The backend stores no chat history:
 * the browser keeps it and sends the recent messages with every request.
 */
@Schema(description = "The conversation so far, oldest message first, ending with the customer's new message.")
public record ChatRequest(
        @NotEmpty @Size(max = 20) List<@Valid @NotNull ChatMessageDto> messages,

        @Schema(description = "Language the assistant answers in", allowableValues = {"de", "en"}, example = "en")
        @NotNull @Pattern(regexp = "de|en") String language) {

    @JsonIgnore
    @AssertTrue(message = "The last message must come from the user")
    public boolean isLastMessageFromUser() {
        return messages == null || messages.isEmpty() || messages.getLast() == null || messages.getLast().fromUser();
    }
}
