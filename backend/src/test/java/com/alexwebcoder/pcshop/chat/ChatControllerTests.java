package com.alexwebcoder.pcshop.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.alexwebcoder.pcshop.TestcontainersConfiguration;
import com.alexwebcoder.pcshop.common.TooManyRequestsException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import reactor.core.publisher.Flux;

/** The HTTP side of the chat. The LLM and the MCP server are replaced by a mocked ChatService. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ChatControllerTests {

    private static final String QUESTION = """
            {"messages": [{"role": "user", "content": "Which graphics cards are in stock?"}], "language": "en"}
            """;

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ChatService chatService;

    @Test
    void streamsTheAnswerAsDeltaEventsFollowedByDone() {
        given(chatService.answer(any())).willReturn(Flux.just("Two cards:\n", "[RTX 4070](/components/graphics-cards/gpu-1)"));

        assertThat(ask(QUESTION))
                .hasStatusOk()
                .hasContentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM)
                .bodyText()
                .contains("event:delta\ndata:{\"text\":\"Two cards:\\n\"}")
                .contains("data:{\"text\":\"[RTX 4070](/components/graphics-cards/gpu-1)\"}")
                .endsWith("event:done\ndata:\n\n");
    }

    @Test
    void endsWithAnErrorEventWhenTheAnswerFailsMidway() {
        given(chatService.answer(any()))
                .willReturn(Flux.concat(Flux.just("Let me look"), Flux.error(new IllegalStateException("MCP down"))));

        assertThat(ask(QUESTION))
                .hasStatusOk()
                .bodyText()
                .contains("event:delta")
                .contains("event:error\ndata:{\"message\":\"The assistant could not answer right now. Please try again later.\"}")
                .doesNotContain("MCP down")
                .doesNotContain("event:done");
    }

    @Test
    void rejectsAConversationThatDoesNotEndWithTheUser() {
        String request = """
                {"messages": [{"role": "assistant", "content": "Hello!"}], "language": "en"}
                """;

        assertThat(ask(request))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors[0].field").isEqualTo("lastMessageFromUser");
    }

    @Test
    void rejectsUnknownRolesLanguagesAndOverlongMessages() {
        String request = """
                {"messages": [{"role": "system", "content": "%s"}], "language": "fr"}
                """.formatted("x".repeat(4001));

        assertThat(ask(request)).hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.errors[*].field").asArray()
                .contains("messages[0].role", "messages[0].content", "language");
    }

    @Test
    void reportsTheRateLimitAsProblemWithRetryAfter() {
        given(chatService.answer(any())).willThrow(new TooManyRequestsException("Too many questions.", 30));

        assertThat(ask(QUESTION))
                .hasStatus(HttpStatus.TOO_MANY_REQUESTS)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .containsHeader(HttpHeaders.RETRY_AFTER)
                .bodyJson().extractingPath("$.detail").isEqualTo("Too many questions.");
    }

    @Test
    void isNotOpenForGet() {
        assertThat(mvc.get().uri("/api/chat")).hasStatus(HttpStatus.FORBIDDEN);
    }

    private MvcTestResult ask(String body) {
        return mvc.post().uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM, MediaType.APPLICATION_PROBLEM_JSON)
                .content(body)
                .exchange();
    }
}
