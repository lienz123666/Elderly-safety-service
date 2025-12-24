package com.bishe.mqtt.service;

import com.bishe.mqtt.service.impl.MqttMessageSender;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * @Describe
 * @CreateTime 2025/12/09 10:40
 * @Author Lez
 */
@SpringBootTest
class MqttMessageSenderTest {
    @Autowired
    private ChatClient chatClient;
    @Autowired
    private MqttMessageSender mqttMessageSender;
    @Test
    void send() {
        String message = "如果老年人在室内摔倒了怎么办？";
        mqttMessageSender.send("elder/iot/lamp/line",chatClient.prompt().user(message).call().content());
    }
    
    @Test
    void testSend() {
    
    }
}
