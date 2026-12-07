package com.alexwebcoder.pcshop.chat;

import java.util.List;

import com.alexwebcoder.pcshop.chat.dto.ChatMessageDto;
import com.alexwebcoder.pcshop.chat.dto.ChatRequest;
import com.alexwebcoder.pcshop.common.ServiceUnavailableException;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;

/**
 * Answers a customer's chat message with Claude. The model gets the shop's MCP tools
 * (search_products, get_product, list_categories) and decides itself when to call them;
 * Spring AI runs that tool loop and streams the final answer.
 */
@Service
class ChatService {

    private final ChatClient chatClient;
    private final ToolCallbackProvider mcpTools;
    private final ChatRateLimiter rateLimiter;
    private final boolean configured;

    ChatService(ChatClient.Builder chatClientBuilder, ToolCallbackProvider mcpTools, ChatRateLimiter rateLimiter,
            @Value("classpath:chat/system-prompt.st") Resource systemPrompt,
            @Value("${spring.ai.anthropic.api-key:}") String apiKey) {
        this.chatClient = chatClientBuilder
                .defaultSystem(systemPrompt)
                // Extended thinking adds little to catalog lookups, and the signed thinking blocks
                // Spring AI sends back during the tool loop are rejected by the API.
                .defaultOptions(AnthropicChatOptions.builder().thinkingDisabled())
                .build();
        this.mcpTools = mcpTools;
        this.rateLimiter = rateLimiter;
        this.configured = StringUtils.hasText(apiKey);
    }

    /**
     * Checks availability and the rate limit right away, so they fail as plain HTTP errors,
     * then returns the answer as a stream of text chunks.
     */
    Flux<String> answer(ChatRequest request) {
        if (!configured) {
            throw new ServiceUnavailableException("The chat assistant is not configured on this server.");
        }
        rateLimiter.acquire();

        List<Message> history = request.messages().stream().map(ChatService::toMessage).toList();
        String language = "de".equals(request.language()) ? "German" : "English";
        // Deferred, so that even fetching the tool list from the MCP server happens inside the stream
        // and a failure there reaches the client as a stream error instead of breaking the response.
        return Flux.defer(() -> chatClient.prompt()
                .system(system -> system.param("language", language))
                .messages(history)
                .tools(mcpTools)
                .stream()
                .content());
    }

    private static Message toMessage(ChatMessageDto message) {
        return message.fromUser() ? new UserMessage(message.content()) : new AssistantMessage(message.content());
    }
}
