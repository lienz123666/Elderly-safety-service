package com.bishe.mqtt.handle;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bishe.mqtt.domain.MqttConfigurationProperties;
import com.bishe.mqtt.domain.entity.Elder;
import com.bishe.mqtt.domain.entity.HealthMetric;
import com.bishe.mqtt.domain.model.MetricPayload;
import com.bishe.mqtt.domain.model.RealtimeMetricMsg;
import com.bishe.mqtt.mapper.ElderMapper;
import com.bishe.mqtt.mapper.HealthMetricMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.time.*;
import jakarta.annotation.PostConstruct;

/**
 * @Describe MQTT入站：topic末段clientId -> elder.bind_key -> 入库 + WebSocket推送
 * @CreateTime 2025-12-23
 * @Author Lez
 */
@Component
@RequiredArgsConstructor
public class ReceiverMessageHandler implements MessageHandler {

    /** 你的增强topic前缀（topic形如 elder/iot/lamp/line_ext/{clientId}） */
    private final ElderMapper elderMapper;
    private final HealthMetricMapper healthMetricMapper;
    private final SimpMessagingTemplate messagingTemplate;
    private final MqttConfigurationProperties mqttConfigurationProperties;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private String topicPrefix;

    @PostConstruct
    void init() {
        topicPrefix = resolveTopicPrefix();
    }

    @Override
    public void handleMessage(Message<?> message) throws MessagingException {
        MessageHeaders headers = message.getHeaders();
        String topic = (String) headers.get("mqtt_receivedTopic");

        // 1) 只处理增强topic
        if (topic == null || topicPrefix == null || !topic.startsWith(topicPrefix)) {
            return;
        }

        // 2) clientId = topic末段，用于绑定老人
        String clientId = topic.substring(topic.lastIndexOf('/') + 1);

        Elder elder = elderMapper.selectOne(new LambdaQueryWrapper<Elder>()
                .eq(Elder::getBindKey, clientId)
                .last("limit 1"));
        if (elder == null) {
            System.out.println("【未绑定老人】clientId=" + clientId + ", payload=" + message.getPayload());
            return;
        }

        // 3) 解析payload（优化A：payload就是原始JSON）
        String payloadStr = String.valueOf(message.getPayload());
        MetricPayload p;
        try {
            p = objectMapper.readValue(payloadStr, MetricPayload.class);
        } catch (Exception e) {
            System.out.println("【payload解析失败】payload=" + payloadStr + ", err=" + e.getMessage());
            return;
        }

        // 4) metricTime：用 header timestamp 补日期 + payload.time 补时分秒毫秒
        long ts = headers.containsKey("timestamp") ? (Long) headers.get("timestamp") : System.currentTimeMillis();
        ZoneId zone = ZoneId.of("Asia/Shanghai");
        LocalDateTime baseTime = Instant.ofEpochMilli(ts).atZone(zone).toLocalDateTime();
        LocalDate date = baseTime.toLocalDate();
        LocalTime time;
        try {
            time = LocalTime.parse(p.getTime()); // "HH:mm:ss.SSS"
        } catch (Exception e) {
            // 若设备time格式异常，兜底用服务器时间
            time = Instant.ofEpochMilli(ts).atZone(zone).toLocalTime();
        }
        LocalDateTime metricTime = LocalDateTime.of(date, time);
        Duration diff = Duration.between(metricTime, baseTime).abs();
        if (diff.toHours() >= 12) {
            if (metricTime.isAfter(baseTime)) {
                metricTime = metricTime.minusDays(1);
            } else {
                metricTime = metricTime.plusDays(1);
            }
        }

        // 5) 入库
        HealthMetric metric = new HealthMetric();
        metric.setElderId(elder.getId());
        metric.setMetricTime(metricTime);
        metric.setBreath(p.getBreath());
        metric.setHeart(p.getHeart());
        metric.setMove(p.getMove());
        metric.setActivityContext(p.getActivityContext());
        metric.setRawJson(payloadStr);
        metric.setCreatedAt(LocalDateTime.now());
        healthMetricMapper.insert(metric);

        // 6) WebSocket 推送给前端（订阅/topic/elder/{elderId}/metrics）
        RealtimeMetricMsg msg = new RealtimeMetricMsg();
        msg.setElderId(elder.getId());
        msg.setClientId(clientId);
        msg.setMetricTime(metricTime.toString());
        msg.setHeart(p.getHeart());
        msg.setBreath(p.getBreath());
        msg.setMove(p.getMove());
        msg.setActivityContext(p.getActivityContext());

        messagingTemplate.convertAndSend("/topic/elder/" + elder.getId() + "/metrics", msg);

        // 可选：日志
        System.out.println("【入库+推送】elderId=" + elder.getId() + ", clientId=" + clientId + ", payload=" + payloadStr);
    }

    private String resolveTopicPrefix() {
        String raw = mqttConfigurationProperties.getSubTopic();
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String[] parts = raw.split(",");
        String first = null;
        for (String part : parts) {
            if (part != null && !part.isBlank()) {
                first = part.trim();
                break;
            }
        }
        if (first == null || first.isBlank()) {
            return null;
        }
        if (first.endsWith("/#") || first.endsWith("/+")) {
            first = first.substring(0, first.length() - 2);
        } else if (first.endsWith("#") || first.endsWith("+")) {
            first = first.substring(0, first.length() - 1);
        }
        if (!first.endsWith("/")) {
            first = first + "/";
        }
        return first;
    }
}
