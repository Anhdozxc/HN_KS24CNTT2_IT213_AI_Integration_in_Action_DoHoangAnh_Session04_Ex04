package com.example.bai4;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

@SpringBootTest(properties = {
        "spring.ai.openai.api-key=test-api-key"
})
class bai4Tests {

    @MockBean
    private ChatModel chatModel;

    @Test
    void contextLoads() {
    }

}


