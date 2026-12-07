package com.alexwebcoder.pcshop.chat;

import com.alexwebcoder.pcshop.chat.dto.ChatRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api")
@Tag(name = "Chat", description = "Shopping assistant that searches the catalog through the shop's MCP server.")
class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final ChatService chatService;

    ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /** Event payloads. Text goes inside JSON, so line breaks in it survive the SSE format. */
    record Delta(String text) {
    }

    record Failure(String message) {
    }

    @PostMapping(path = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(
            summary = "Ask the shopping assistant",
            description = "Streams the answer as Server-Sent Events: any number of `delta` events with "
                    + "`{\"text\": …}` chunks, then `done`, or `error` with `{\"message\": …}` if the answer "
                    + "fails midway. Errors before the stream starts are Problem Details. Send the header "
                    + "`Accept: text/event-stream, application/problem+json`.")
    @ApiResponse(responseCode = "200", description = "The answer, streamed.")
    @ApiResponse(responseCode = "400", description = "Invalid conversation.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Too many chat messages; see the Retry-After header.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "The assistant is not configured on this server.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    Flux<ServerSentEvent<Object>> chat(@Valid @RequestBody ChatRequest request) {
        return chatService.answer(request)
                .map(text -> event("delta", new Delta(text)))
                .concatWithValues(event("done", ""))
                .onErrorResume(error -> {
                    log.warn("Chat answer failed", error);
                    return Flux.just(event("error",
                            new Failure("The assistant could not answer right now. Please try again later.")));
                });
    }

    private static ServerSentEvent<Object> event(String name, Object data) {
        return ServerSentEvent.builder(data).event(name).build();
    }
}
