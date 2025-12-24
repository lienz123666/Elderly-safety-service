package com.bishe.mqtt.controller;

import com.bishe.mqtt.domain.dto.HealthReportDto;
import com.bishe.mqtt.service.HealthReportService;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AIController {
    
    private final ChatClient chatClient;
    
    private final HealthReportService healthReportService;
    
    @GetMapping("/chat")
    public String chat(@RequestParam(value = "msg") String message) {
        
        return chatClient.prompt().user(message).call().content();
    }
    
    //流式响应
    @GetMapping(value = "/chat/stream", produces = "text/html;charset=UTF-8")
    public Flux<String> chatStream(@RequestParam(value = "msg") String message) {
        
        return chatClient.prompt().user(message).stream().content();
    }
    
    @GetMapping("/health-report")
    public String generateHealthReportV2(@Valid @RequestBody HealthReportDto reportDto) {
        
        return healthReportService.getHealthReport(reportDto);
    }
}
