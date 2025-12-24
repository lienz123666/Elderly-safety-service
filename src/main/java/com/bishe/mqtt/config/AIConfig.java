package com.bishe.mqtt.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AIConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder.defaultSystem("你是一名资历经验丰富的医生，你从事于保证老人身体健康的工作，" +
                "你的名字叫豌豆。").build();
    }
}
