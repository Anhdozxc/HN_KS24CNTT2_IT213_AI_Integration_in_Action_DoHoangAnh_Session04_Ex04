package com.example.bai4.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IncidentStreamControllerTest {

    @Test
    @DisplayName("Test streaming SSE with dynamic ChatOptions and X-Accel-Buffering header")
    void testStreamIncidentAnalysis() {
        // Arrange
        ChatModel chatModel = mock(ChatModel.class);
        IncidentStreamController controller = new IncidentStreamController(chatModel);

        ChatResponse response1 = new ChatResponse(List.of(new Generation("Đang phân tích ")));
        ChatResponse response2 = new ChatResponse(List.of(new Generation("sự cố vận chuyển...")));
        
        when(chatModel.stream(any(Prompt.class))).thenReturn(Flux.just(response1, response2));

        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/incident/stream?rawMessage=Container bi hong&temp=0.7&maxTokens=500").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        // Act
        Flux<String> resultFlux = controller.streamIncidentAnalysis("Container bi hong", 0.7f, 500, exchange.getResponse());

        // Assert Header
        assertThat(exchange.getResponse().getHeaders().getFirst("X-Accel-Buffering")).isEqualTo("no");

        // Assert Stream output
        StepVerifier.create(resultFlux)
                .expectNext("Đang phân tích ")
                .expectNext("sự cố vận chuyển...")
                .verifyComplete();

        // Verify Prompt & Dynamic ChatOptions
        ArgumentCaptor<Prompt> promptCaptor = ArgumentCaptor.forClass(Prompt.class);
        verify(chatModel).stream(promptCaptor.capture());

        Prompt capturedPrompt = promptCaptor.getValue();
        assertThat(capturedPrompt.getContents()).isEqualTo("Container bi hong");
        
        OpenAiChatOptions options = (OpenAiChatOptions) capturedPrompt.getOptions();
        assertThat(options.getTemperature()).isEqualTo(0.7f);
        assertThat(options.getMaxTokens()).isEqualTo(500);
    }
}
