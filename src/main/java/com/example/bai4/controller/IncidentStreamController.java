package com.example.bai4.controller;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/incident")
public class IncidentStreamController {

    private final ChatModel chatModel;

    public IncidentStreamController(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamIncidentAnalysis(
            @RequestParam(name = "rawMessage") String rawMessage,
            @RequestParam(name = "temp", defaultValue = "0.5") Float temp,
            @RequestParam(name = "maxTokens", defaultValue = "1000") Integer maxTokens,
            ServerHttpResponse response
    ) {
        response.getHeaders().add("X-Accel-Buffering", "no");

        OpenAiChatOptions chatOptions = OpenAiChatOptions.builder()
                .withTemperature(temp)
                .withMaxTokens(maxTokens)
                .build();

        Prompt prompt = new Prompt(rawMessage, chatOptions);

        return chatModel.stream(prompt)
                .map(chatResponse -> {
                    if (chatResponse.getResult() != null &&
                        chatResponse.getResult().getOutput() != null &&
                        chatResponse.getResult().getOutput().getContent() != null) {
                        return chatResponse.getResult().getOutput().getContent();
                    }
                    return "";
                })
                .filter(chunk -> !chunk.isEmpty());
    }
}
