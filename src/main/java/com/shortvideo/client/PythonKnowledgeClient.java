package com.shortvideo.client;


import com.shortvideo.pojo.dto.ai.KnowledgeUpsertDeleteDTO;
import com.shortvideo.pojo.dto.ai.KnowledgeUpsertRequestDTO;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.*;

/*
调用python知识库内部接口
三个约束
1. 只在后台线程里调 审核接口的执行线程不能同步等它
2. 单线程+有界队列 写索引是低频操作 串行避免同一个视频的请求交织
3. 队列满了直接丢了(warn) 不能丢回到主线程阻塞业务 丢了的视频以后可以用 rebuild 补
改为rabbitmq后只做一件事 发一次http 成功返回 失败抛异常
异步 重试 幂等 死信交给消费者
 */
@Component
@Slf4j
public class PythonKnowledgeClient {
    private final RestClient restClient;
    private final String internalToken;
//    private final ExecutorService executor;

    public PythonKnowledgeClient(@Value("${ai.assistant.base-url}") String baseUrl,
                                 @Value("${ai.internal-token}") String internalToken
                                 ) {
        this.internalToken = internalToken;
        SimpleClientHttpRequestFactory factory= new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        // 长视频的core_text可能切十几块 分两批embedding 所以超时设长点
        factory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    //同步写入 失败抛异常 由消费者判断进死信还是重试
    public void upsert(KnowledgeUpsertRequestDTO req){
        // 用 String 会在响应流被截断时抛 MalformedInputException（UTF-8 中文被切在半个字符上），
        // byte[] 不解码，能稳定拿到原始字节；再显式按 UTF-8 解。
        ResponseEntity<byte[]> resp  = restClient.post()
                .uri("/internal/knowledge/upsert")
                .header("Accept","application/json")
                .header("X-Internal-Token",internalToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(req)
                .retrieve()
                .toEntity(byte[].class);

        String body = new String(resp.getBody() == null ? new byte[0] : resp.getBody(),
                StandardCharsets.UTF_8);
        log.info("[rag] upsert video={} HTTP {} ct={} bytes={} resp={}",
                req.getSourceId(), resp.getStatusCode().value(),
                resp.getHeaders().getFirst("Content-Type"), body.length(),
                body.length() > 200 ? body.substring(0, 200) : body);
    }

    //同步删除 响应体用不到
    public void delete(String source,String sourceId){
        restClient.post()
                .uri("/internal/knowledge/delete")
                .header("X-Internal-Token",internalToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new KnowledgeUpsertDeleteDTO(source, sourceId))
                .retrieve()
                .toBodilessEntity();
    }


//    public PythonKnowledgeClient(@Value("${ai.assistant.base-url}") String baseUrl,
//                                 @Value("${ai.internal-token}") String internalToken
//                                 ) {
//        this.internalToken = internalToken;
//        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
//        factory.setConnectTimeout(Duration.ofSeconds(2));
//        // 长视频的core_text可能切十几块 分两批embedding 所以超时设长点
//        factory.setReadTimeout(Duration.ofSeconds(15));
//        this.restClient = RestClient.builder()
//                .baseUrl(baseUrl)
//                .requestFactory(factory)
//                .build();
//
//        this.executor = new ThreadPoolExecutor(
//                1,1, // 核心线程数和最大线程数设为1，表示单线程
//                0L,
//                TimeUnit.MILLISECONDS,
//                new ArrayBlockingQueue<>(500),
//                r -> {
//                    Thread t = new Thread(r,"rag-index");
//                    t.setDaemon(true); // 别拖住JVM退出 开启守护线程
//                    return t;
//                },
//                new ThreadPoolExecutor.AbortPolicy()
//        );
//    }
//
//    // 审核通过后调用：异步写入/覆盖该视频的知识块
//    public void upsertAsync(KnowledgeUpsertRequestDTO req){
//        submit("upsert video="+ req.getSourceId(),() -> {
////            String resp = restClient.post()
////                    .uri("/internal/knowledge/upsert")
////                    .header("X-Internal-Token", internalToken)
////                    .contentType(MediaType.APPLICATION_JSON)
////                    .body(req)
////                    .retrieve()
////                    .body(String.class);
////            log.info("[rag] 索引成功 video={} resp={}", req.getSourceId(), resp);
//            // 用String(底层StringHttpMessageConverter能接受*/*)的时候会偶尔发生流问题 不是没有对应转换器问题
//            // 可能是转换器在读取响应体时抛出了IOException或者解码异常
//            //java.nio.charset.MalformedInputException 的经典消息，意思是「解码器在位置 1 处遇到了不完整的输入」——一个 UTF-8 中文字符是 3 字节，
//            // 如果响应流在读到 1~2 字节时被截断，charset 解码器就会抛这个。这几乎可以锁定是「响应体被中途截断」，而不是「Content-Type 不对」。
//            // 可能是Spring自己的SimpleClientHttpRequestFactory 走 HttpURLConnection，底层有连接池 与uvicorn 默认 keep-alive 5 秒就关连接，
//            // Java 侧不知道，还从池里拿这条「已死但没死透」的连接去写请求，读回来就是残包
//            ResponseEntity<byte[]> resp = restClient.post()
//                    .uri("/internal/knowledge/upsert")
//                    .header("Accept", "application/json")
//                    .header("X-Internal-Token", internalToken)
//                    .contentType(MediaType.APPLICATION_JSON)
//                    .body(req)
//                    .retrieve()
//                    .toEntity(byte[].class);
//
//            String body = new String(resp.getBody() == null ? new byte[0]: resp.getBody(), StandardCharsets.UTF_8);
//
//            // 3. 出事时能定位：状态码 + Content-Type + 字节数 全打出来
//            log.info("[rag] upsert video={} HTTP {} ct={} bytes={}",
//                    req.getSourceId(), resp.getStatusCode().value(),
//                    resp.getHeaders().getFirst("Content-Type"), body.length());
//        });
//    }
//
//    //视频下架删除时调用 将它的知识块全部清掉
//    public void deleteAsync(String source,String sourceId){
//        submit("delete "+source + "=" + sourceId,()->{
//            restClient.post()
//                    .uri("/internal/knowledge/delete")
//                    .header("X-Internal-Token", internalToken)
//                    .contentType(MediaType.APPLICATION_JSON)
//                    .body(new KnowledgeUpsertDeleteDTO(source,sourceId))
//                    .retrieve()
//                    .body(String.class);
//            log.info("[rag] 删除索引成功 {}={}", source, sourceId);
//        });
//    }
//
//    // 异步提交任务
//    private void submit(String desc, Runnable task) {
//        try {
//            executor.execute(() -> {
//                try {
//                    task.run();
//                } catch (RestClientResponseException e) {
//                    // Python 侧 401/422/503 会走到这里，body 里有真实原因
//                    log.warn("[rag] {} 失败 HTTP {}: {}",
//                            desc, e.getStatusCode().value(), e.getResponseBodyAsString());
//                } catch (Exception e) {
//                    // 超时、Python 没启动、连接被拒：都只记日志，不影响业务
//                    log.warn("[rag] {} 失败: {}", desc, e.getMessage());
//                }
//            });
//
//        } catch (RejectedExecutionException e) {
//            log.warn("[rag] 索引队列已满，本次跳过: {}", desc);
//    }
//    }
//@PreDestroy
//public void shutdown(){
//        executor.shutdown();
//}


}
