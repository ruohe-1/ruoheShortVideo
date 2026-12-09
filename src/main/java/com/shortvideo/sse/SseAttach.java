package com.shortvideo.sse;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

// SSE附着器 把redis stream里的历史事件+后续增量 原样写给浏览器
@Slf4j
@Component
@RequiredArgsConstructor
public class SseAttach {
    // 空闲多久没有任何事件就收尾（毫秒）。AI 回答用 45s，任务进度可以给到 10 分钟
    private static final long PING_EVERY_TICKS = 25;

    private final SseBus sseBus;
    // 将redis中的事件读出并写给浏览器
    public ResponseEntity<StreamingResponseBody> attach(String key, long from,
                                                        long idleMillis, Set<String> stopEvents){
        StreamingResponseBody body = out -> {
            long sent = Math.max(from,0);
            String lastId = sent > 0 ? sent+"-0":"0-0";
            long deadline = System.currentTimeMillis() + idleMillis + 5 * 60_000L;
            long lastEventAt = System.currentTimeMillis();
            int ticks = 0; // ping 专用计数，不能和 sent 混用
            try {
                while(System.currentTimeMillis() < deadline){
                    List<SseBus.Entry> batch = sseBus.read(key,lastId);
                    if(batch.isEmpty()) {
                        Thread.sleep(200);
                        if(++ticks % PING_EVERY_TICKS == 0){
                            out.write(": ping\n\n".getBytes(StandardCharsets.UTF_8));
                            out.flush();
                        }
                        // 如果空转太久就写入一个中断事件
                        if (System.currentTimeMillis() - lastEventAt > idleMillis) {
                            write(out, sent, "error",
                                    "{\"code\":\"INTERRUPTED\",\"message\":\"进度连接已结束，请刷新查看结果\"}");
                            return;
                        }
                        continue;
                    }
                    for(SseBus.Entry entry : batch){
                        lastId = entry.redisId();
                        if(entry.seq() <= sent) continue;
                        sent = entry.seq();
                        lastEventAt = System.currentTimeMillis();
                        write(out,entry.seq(),entry.event(),entry.json());
                        if(stopEvents.contains(entry.event())) return;
                    }
                }

            }catch (IOException e){
                log.debug("[sse] 浏览器断开 key={}", key);
            }catch (InterruptedException e){
                Thread.currentThread().interrupt();
            }catch (Exception e){
                log.error("[sse] 事件流出错 key={}", key, e);
            }
        };
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .header(HttpHeaders.CACHE_CONTROL, "no-cache")
                .header("X-Accel-Buffering", "no")
                .body(body);
    }
    private static void write(OutputStream out,long seq,String event,String json) throws IOException{
        out.write(("id: "+ seq + "\nevent: "+ event+"\ndata: "+ json + "\n\n")
                .getBytes(StandardCharsets.UTF_8));
        out.flush();
    }


}
