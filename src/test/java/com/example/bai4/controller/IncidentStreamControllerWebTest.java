package com.example.bai4.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.FluxExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IncidentStreamControllerWebTest {

    @Test
    @DisplayName("WebTestClient: Verify SSE response stream, MIME type, and X-Accel-Buffering header")
    void testStreamEndpointWithWebTestClient() {
        ChatModel chatModel = mock(ChatModel.class);
        IncidentStreamController controller = new IncidentStreamController(chatModel);
        WebTestClient testClient = WebTestClient.bindToController(controller).build();

        ChatResponse chunk1 = new ChatResponse(List.of(new Generation("Phat hien su co ")));
        ChatResponse chunk2 = new ChatResponse(List.of(new Generation("tai kho lanh A.")));

        when(chatModel.stream(any(Prompt.class))).thenReturn(Flux.just(chunk1, chunk2));

        FluxExchangeResult<String> result = testClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/incident/stream")
                        .queryParam("rawMessage", "Canh bao nhiet do kho lanh")
                        .queryParam("temp", 0.3)
                        .queryParam("maxTokens", 500)
                        .build())
                .accept(MediaType.TEXT_EVENT_STREAM)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM)
                .expectHeader().valueEquals("X-Accel-Buffering", "no")
                .returnResult(String.class);

        StepVerifier.create(result.getResponseBody())
                .expectNext("Phat hien su co ")
                .expectNext("tai kho lanh A.")
                .verifyComplete();
    }
}
