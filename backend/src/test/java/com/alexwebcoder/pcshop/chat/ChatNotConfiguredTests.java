package com.alexwebcoder.pcshop.chat;

import static org.assertj.core.api.Assertions.assertThat;

import com.alexwebcoder.pcshop.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Without an API key the shop still starts; only the chat answers 503. */
@SpringBootTest(properties = "spring.ai.anthropic.api-key=")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ChatNotConfiguredTests {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void answersServiceUnavailable() {
        assertThat(mvc.post().uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM, MediaType.APPLICATION_PROBLEM_JSON)
                .content("""
                        {"messages": [{"role": "user", "content": "Hi"}], "language": "de"}
                        """))
                .hasStatus(HttpStatus.SERVICE_UNAVAILABLE)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.detail").isEqualTo("The chat assistant is not configured on this server.");
    }
}
