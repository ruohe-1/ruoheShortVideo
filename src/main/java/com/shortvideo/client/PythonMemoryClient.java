package com.shortvideo.client;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shortvideo.pojo.dto.ai.AiProfileRequestDTO;
import com.shortvideo.pojo.dto.ai.AiSummaryRequestDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.time.Duration;


// 调用 python 的 /internal/summary
// 同步调用：消费者线程本来就是后台线程，慢一点不影响用户
@Component
@Slf4j
public class PythonMemoryClient {
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String internalToken;

    public PythonMemoryClient(
            @Value("${ai.assistant.base-url}") String baseUrl,
            @Value("${ai.internal-token}") String internalToken,
            ObjectMapper objectMapper
    ){
        this.internalToken = internalToken;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        // 坑：setReadTimeout(int) 的单位是「毫秒」，写 60 就是 60ms，模型还没开始回答就已经超时了
        // 统一用 Duration 重载，避免单位踩坑（摘要一次 1.5s 左右，给 60s 足够）
        factory.setReadTimeout(Duration.ofSeconds(60));
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }
    // 返回新摘要；失败直接抛异常，由消费者记账（不重试，下一轮会再触发）
    public String summarize(AiSummaryRequestDTO req){
        ResponseEntity<byte[]> rep = restClient.post()
                .uri("/internal/summary")
                .header("Accept","application/json")
                .header("X-Internal-Token", internalToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(req)
                .retrieve()
                .toEntity(byte[].class);
        String body = new String(rep.getBody() == null ? new byte[0] : rep.getBody(), StandardCharsets.UTF_8);
        try {
            JsonNode jsonNode = objectMapper.readTree(body);
            return jsonNode.path("summary").asText("");
        }catch (Exception e){
            throw new IllegalStateException("摘要响应不是合法 JSON: " + body, e);
        }
    }
    // 返回新长期用户画像；失败直接抛异常，由消费者记账（不重试，下一轮会再触发）
    public String profile(AiProfileRequestDTO req){
        ResponseEntity<byte[]> rep = restClient.post()
                .uri("/internal/profile")
                .header("Accept","application/json")
                .header("X-Internal-Token", internalToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(req)
                .retrieve()
                .toEntity(byte[].class);

        String body = new String(rep.getBody() == null ? new byte[0] : rep.getBody(), StandardCharsets.UTF_8);
        try {
            JsonNode jsonNode = objectMapper.readTree(body);
            return jsonNode.path("profile").asText("");
        }catch (Exception e){
            throw new IllegalStateException("用户画像响应不是合法 JSON: " + body, e);
        }
    }
}
