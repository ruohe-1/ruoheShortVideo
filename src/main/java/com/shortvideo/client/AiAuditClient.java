package com.shortvideo.client;


import com.shortvideo.pojo.dto.ai.*;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Component
@Slf4j
public class AiAuditClient {

    // ai审核 聊天 客户端 短时间生成结果的接口
    private final RestClient restClient;
    // 生成AI审核的客户端接口
    private final RestClient assistClient;
    public AiAuditClient(@Value("${ai.audit.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5)); // 连接超时 5 秒
        factory.setReadTimeout(Duration.ofSeconds(180)); // 读取超时 180 秒 审核最坏路径：下载视频 + 5 帧 OCR + 3 张 VLM
        // 这里读超时不设久一点的话 会超时 发生在“读响应体”阶段，Spring 拼错误信息时手上没有响应头，
        // 就用默认的 application/octet-stream 兜底，看着像 content-type 问题；真因藏在 cause 里
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();

        SimpleClientHttpRequestFactory factory1 = new SimpleClientHttpRequestFactory();
        factory1.setConnectTimeout(Duration.ofSeconds(5)); // 连接超时 5 秒
        factory1.setReadTimeout(Duration.ofSeconds(300)); // 读取超时 300 秒 多 agent 要跑很久
        this.assistClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory1)
                .build();
    }


    //调用Python ai审核接口
    // todo 给审核加一次重试，别让用户传完 3 分钟视频最后卡在"审核中" 已完成
    public AiAuditResponseDTO callAiAudit(AiAuditRequestDTO aiAuditRequestDTO) {
       for(int attempt = 1; attempt <= 2; attempt++){
           try{
               return restClient.post()
                       .uri("/audit")
                       .contentType(MediaType.APPLICATION_JSON)
                       .body(aiAuditRequestDTO)
                       .retrieve()
                       .body(AiAuditResponseDTO.class);
           }catch (Exception e)
           {
               // 打印完整栈：超时类的错误文案会伪装成 content-type 问题，只有 cause 里才是真相
//               log.error("调用Python ai审核接口异常，exception", e);
               log.warn("调用Python ai审核接口失败 attempt={} cause={}", attempt,
                       e.getCause() == null ? e.getClass().getSimpleName() : e.getCause(), e);
           }
       }
       return null;
    }

    //调用Python ai聊天接口
    public AiChatResponseDTO chat(AiChatRequestDTO requestDTO) {
       try {
           return restClient.post()
                   .uri("/chat")
                   .contentType(MediaType.APPLICATION_JSON)
                   .body(requestDTO)
                   .retrieve()
                   .body(AiChatResponseDTO.class);
       }catch (Exception e){
           log.error("调用Python ai聊天接口异常，exception {}", e.getMessage());
           return null;
       }
    }

    //调用python ai标题生成接口
    public AiTitleResponseDTO generateTitle(AiTitleRequestDTO requestDTO) {
       try {
           return assistClient.post()
                   .uri("/assist")
                   .contentType(MediaType.APPLICATION_JSON)
                   .body(requestDTO)
                   .retrieve()
                   .body(AiTitleResponseDTO.class);
       }catch (Exception e){
           log.error("调用Python ai标题生成接口异常，exception {}", e.getMessage());
           return null;
       }
    }
}
