package com.shortvideo.client;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shortvideo.pojo.dto.ai.AssistantChatRequestDTO;
import com.shortvideo.pojo.dto.ai.AssistantChatResponseDTO;
import com.shortvideo.sse.SseSink;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;


// 调python接口
@Component
@Slf4j
public class AiAssistantClient {
    @Value("${ai.internal-token}")
    private String internalToken;

    private final RestClient restClient;
    private final HttpClient httpClient;   // 流式用（需要拿到原始 InputStream）
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    public AiAssistantClient(@Value("${ai.assistant.base-url}") String baseUrl,
                             ObjectMapper objectMapper) {
        this.baseUrl = baseUrl;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));// 连不上 Python 就 5 秒失败
        factory.setReadTimeout(Duration.ofSeconds(60)); // 读取超时 60 秒
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();

        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)   // ← 加这一行，明确用 1.1，别去试 h2c
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }
    // 非流式 兜底可用
    public AssistantChatResponseDTO chat(AssistantChatRequestDTO req){
        return restClient.post()
                .uri("/assistant/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .body(req)
                .retrieve()
                .body(AssistantChatResponseDTO.class);
    }
    //重载
//    public void streamTo(AssistantChatRequestDTO req, OutputStream outputStream) throws IOException {
//        streamTo(req, outputStream, null);
//    }

    //流式 把pythonSEE字节原样推到前端
// 这里故意不做"解析事件再重新拼"——原样搬运最不容易出错，todo 已改为解析事件 因为得落库
// 也意味着以后再往事件里加字段（比如 citation），Java 一行都不用改。
// todo 已改为 解析后写进sink 以前是每行原样转发给浏览器 现在改为解析成事件再交给sink 因为sink可能是redis 必须结构化进去
//    public void streamTo(AssistantChatRequestDTO req, OutputStream outputStream,
//                         BiConsumer<String,String> onEvent) throws IOException {
//        String json = objectMapper.writeValueAsString(req);
//        HttpRequest request = HttpRequest.newBuilder()
//                .uri(URI.create(baseUrl + "/assistant/chat/stream"))
//                .timeout(Duration.ofSeconds(120)) //todo 超时时间后续得改
//                .header("Content-Type", "application/json")
//                .header("Accept", "text/event-stream")
//                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
//                .build();
//
//        HttpResponse<InputStream> response;
//        try {
//            response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
//        }catch (InterruptedException e) {
//            Thread.currentThread().interrupt();
//            throw new IOException("调用 AI 流式接口被中断", e);
//        }
//        if(response.statusCode() != 200){
//            throw new IOException("Python 流式接口返回 " + response.statusCode());
//        }
//        try(InputStream inputStream = response.body()){
////            byte[] buffer = new byte[4096];
////            int bytesRead;
////            while ((bytesRead = inputStream.read(buffer)) != -1) { // 按字节读会可能刚好把一条data切开 换成按行读
////                outputStream.write(buffer, 0, bytesRead);
////                outputStream.flush();  // 关键：不 flush 内容会攒在缓冲区，用户看到的是"一次性出现"
////            }
//            BufferedReader reader = new BufferedReader(
//                    new InputStreamReader(inputStream, StandardCharsets.UTF_8));
//            String event = "message"; // 默认事件类型是message
//            StringBuilder data = new StringBuilder(); // 存储当前事件的数据data
//            String line;
//            while ((line = reader.readLine()) != null){
//                // 原样转发：事件边界靠空行，浏览器那边不用等整段结束
//                // 自己加\n 因为readLine()不包括行尾符
//                outputStream.write((line + "\n").getBytes(StandardCharsets.UTF_8));
//                // event: message \n
//                // data: <data>\n
//                // \n reader.readLine()会读到换行符为止 吃掉换行符 所以得手动加 当为空的时候 data是完整的
//                if(line.isEmpty()){ // 读到空行了 一个SSE事件结束 data是完整的
//                    outputStream.flush();//强制把空行也写出去
//                    dispatchEvent(onEvent,event,data.toString());
//                    // 清理现场，准备迎接下一个事件
//                    event = "message";
//                    data.setLength(0);
//                    continue;
//                }
//                if(line.startsWith("event: ")){
//                    event = line.substring(6).trim();
//                }else if(line.startsWith("data: ")){
//                    if(data.length() > 0){
//                        data.append("\n");
//                    }
//                    data.append(line.substring(5).trim());
//                }
//            }
//            //兜底 防止最后一条数据没有空行结束
//            outputStream.flush();
//            dispatchEvent(onEvent, event, data.toString());
//        }
//
//
//    }
public void streamTo(AssistantChatRequestDTO req, SseSink sink,
                     BiConsumer<String,String> onEvent) throws IOException {
    String json = objectMapper.writeValueAsString(req);
    HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/assistant/chat/stream"))
            .timeout(Duration.ofSeconds(120)) //todo 超时时间后续得改
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream")
            .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
            .build();

    HttpResponse<InputStream> response;
    try {
        response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
    }catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("调用 AI 流式接口被中断", e);
    }
    if(response.statusCode() != 200){
        throw new IOException("Python 流式接口返回 " + response.statusCode());
    }

    try(InputStream in = response.body();
        BufferedReader reader = new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){

        String line;
        String event = "";
        StringBuilder data = new StringBuilder();
        while ((line = reader.readLine()) != null){
            if(line.isEmpty()){
                // 一个事件结束：先写进 sink（浏览器/Redis），再回调业务层累加
                if(data.length() > 0){
                    String name = event.isEmpty() ? "message": event;
                    sink.sendRaw(name,data.toString());
                    dispatchEvent(onEvent,name,data.toString());
                }
                event = "";
                data.setLength(0);
                continue;
            }
            if(line.startsWith("event: ")){
                event = line.substring(7).trim();
            }else if(line.startsWith("data: ")){
                if(data.length() > 0) data.append("\n");
                String value = line.substring(5);
                data.append(value.startsWith(" ") ? value.substring(1) : value);
            }
        }

        // 结尾可能还有一个没带空行的事件
        if (data.length() > 0) {
            String name = event.isEmpty() ? "message" : event;
            sink.sendRaw(name, data.toString());
            dispatchEvent(onEvent, name, data.toString());
        }
    }
}


    // BiConsumer<String, String> onEvent 事件处理器 将事件类型和数据回传给业务层
    // 相当于是搬运工
    private void dispatchEvent(BiConsumer<String, String> onEvent, String event, String data) {
        if(onEvent == null || data.isEmpty()){
            return;
        }
        try {
            onEvent.accept(event, data);
        } catch (Exception e) {
            log.error("处理 SSE 事件时出错", e);
        }
    }

    // 无效化缓存(反馈点踩时触发 删除语义缓存)
    public String invalidate(Long UserId,String question){
        try {
            Map<String, String> params = new HashMap<>();
            params.put("userId", String.valueOf(UserId));
            params.put("question", question);
            String body = objectMapper.writeValueAsString(params);
            String response =  restClient.post()
                    .uri("/internal/cache/invalidate")
                    .body(body)
                    .header("X-Internal-Token",internalToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(String.class);
            JsonNode jsonNode = objectMapper.readTree(response);
            return jsonNode.path("ok").asText("");
        }catch (Exception e){
            log.error("删除语义缓存时出错", e);
            return "false";
        }

    }

}
