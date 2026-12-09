package com.shortvideo.sse;


import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

// 直连浏览器：写一条 SSE 事件到 HTTP 响应流，写完立刻 flush
@Slf4j
@RequiredArgsConstructor
public class DirectSseSink implements SseSink {

    private final OutputStream outputStream;
    private final ObjectMapper objectMapper;
    private long seq = 0;


    @Override
    public void send(String event, Object data) {
        try {
            sendRaw(event,objectMapper.writeValueAsString(data));
        }catch (Exception e){
            log.debug("[ai] 事件序列化失败 event={}", event, e);
        }
    }


    @Override
    public void sendRaw(String event, String json) {
        try {
            String block = "id: "+ (++seq) + "\nevent: "+event + "\ndata: "+json + "\n\n";
            outputStream.write(block.getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
        } catch (Exception e) {
            // 浏览器断开：这里不抛，让生成继续跑完、照常落库
            log.debug("[ai] 写 SSE 失败（浏览器可能已断开）event={}", event);
        }
    }
}
