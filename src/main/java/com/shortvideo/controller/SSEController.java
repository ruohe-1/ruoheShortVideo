package com.shortvideo.controller;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.shortvideo.common.Result;
import com.shortvideo.exceptionHandler.BusinessException;
import com.shortvideo.mapper.AssistTaskMapper;
import com.shortvideo.pojo.entity.ai.AssistTask;
import com.shortvideo.services.AssistTaskServices;
import com.shortvideo.sse.SseAttach;
import com.shortvideo.sse.SseBus;
import com.shortvideo.sse.SseEmitterManager;
import com.shortvideo.util.CurrentHolderUtil;
import com.shortvideo.util.JwtUtil;
import com.shortvideo.util.RedisConstants;
import jakarta.annotation.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/ai/task")
public class SSEController {
    @Resource
    private AssistTaskMapper assistTaskMapper;
    @Resource
    private JwtUtil jwtUtil;
    @Resource
    private SseEmitterManager sseEmitterManager;
    @Resource
    private ObjectMapper objectMapper;
    @Resource
    private AssistTaskServices assistTaskServices;
    @Resource
    private SseAttach sseAttach;
    @Resource
    private SseBus sseBus;

    // 原始
    // 后端在返回url的时候已经生成uuid 前端传递token
//    @GetMapping("/task/{taskId}/stream")
//    public SseEmitter stream(@PathVariable String taskId,
//                             @RequestParam String token){
//        if(!jwtUtil.validateToken(token)) throw new BusinessException("登录失效");
//        Long userId = jwtUtil.getUserIdFromToken(token);
//        AssistTask task = assistTaskMapper.selectByTaskId(taskId);
//        if(task == null || !task.getUserId().equals(userId)){
//            throw new BusinessException("任务不存在");
//        }
//        // 创建 SseEmitter
//        SseEmitter emitter = sseEmitterManager.create(taskId);
//        //连上之前任务可能已经完成 补一次DB快照
//        if(task.getStatus().equals("SUCCESS") || task.getStatus().equals("FAILED")){
//            sseEmitterManager.complete(taskId);
//            sseEmitterManager.push(taskId, "done", task.getResultJson());
//        }
//        return emitter;
//
//    }
    // 第一次
//    统一修改为请求头传递token 前端用fetch流带token 但是这里是SSE异步请求 得立马把userId取出来
//    @GetMapping("/{taskId}/stream")
//    public SseEmitter stream(@PathVariable String taskId){
//        Long userId = CurrentHolderUtil.getCurrent();
//        AssistTask task = assistTaskMapper.selectByTaskId(taskId);
//        if( task == null || !task.getUserId().equals(userId) ) throw new BusinessException("任务不存在");
//        // 创建 SseEmitter
//        SseEmitter emitter = sseEmitterManager.create(taskId);
//        //先补一次快照 可能连上之前已经有进度/结束了
//        Map<String,Object> snapshot = new HashMap<>();
//        snapshot.put("status", task.getStatus()); // PENDING/PROCESSING/SUCCESS/FAILED
//        snapshot.put("progress", task.getProgress() == null ? 0: task.getProgress());
//        snapshot.put("msg", task.getProgressMsg() == null ? "": task.getProgressMsg());
//        sseEmitterManager.send(taskId, emitter, "progress", snapshot);
//        // 终态补结果并关闭
//        if(task.getStatus().equals("SUCCESS")){
//            sseEmitterManager.send(taskId, emitter, "done", parseResult(task.getResultJson())); //转成对象
//            sseEmitterManager.complete(taskId);
//        } else if (task.getStatus().equals("FAILED")) {
//            Map<String,Object> failData = new HashMap<>();
//            failData.put("msg",task.getFailReason() == null ? "生成失败": task.getFailReason());
//            sseEmitterManager.send(taskId, emitter, "failed", failData);
//        }
//
//        return emitter;
//    }
    // 第二次(改为了多实例)
    @GetMapping("/{taskId}/stream")
    public ResponseEntity<StreamingResponseBody> stream(@PathVariable String taskId){
        Long userId = CurrentHolderUtil.getCurrent();
        // 在上传接口处已经异步生成了任务
        AssistTask task = assistTaskMapper.selectByTaskId(taskId);
        if(task == null || !task.getUserId().equals(userId)) throw new BusinessException("任务不存在");
        String key = RedisConstants.AI_TASK_STREAM_PREFIX + taskId;
        // 如果任务已经完成或失败，则返回结果
        if("SUCCESS".equals(task.getStatus()) || "FAILED".equals(task.getStatus())){
            // 先写一次数据库快照到前端 然后结束
            boolean ok = "SUCCESS".equals(task.getStatus());
            StreamingResponseBody body = out -> {
                String ev = ok ? "done" : "failed";
                String json = ok ? objectMapper.writeValueAsString(parseResult(task.getResultJson()))
                        : objectMapper.writeValueAsString(Map.of("msg",
                        task.getFailReason() == null ? "生成失败" : task.getFailReason()));
                out.write(("id: 1\nevent: "+ ev + "\ndata: "+ json + "\n\n").getBytes(StandardCharsets.UTF_8));
                out.flush();
            };
            return ResponseEntity.ok().contentType(MediaType.TEXT_EVENT_STREAM)
                    .header(HttpHeaders.CACHE_CONTROL, "no-cache")
                    .header("X-Accel-Buffering", "no").body(body);
        }
        // 进行中的状况 先补DB快照 保证刷新时立刻看到当前进度，再附着事件流
        sseBus.sink(key).send("progress", Map.of(
                "status", task.getStatus(),
                "progress", task.getProgress() == null ? 0 : task.getProgress(),
                "msg", task.getProgressMsg() == null ? "" : task.getProgressMsg()));

        return sseAttach.attach(key, 0, 10 * 60_000L, Set.of("done", "failed"));
    }




    private Object parseResult(String resultJson) {
        if(resultJson == null || resultJson.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(resultJson, Object.class);
        }catch (Exception e){
            return Map.of();
        }
    }

    //AI 失败后重新生成：重置任务并重新投 MQ
    @PostMapping("/{taskId}/retry")
    public Result<Void> retry(@PathVariable String taskId) {
        assistTaskServices.retry(taskId, CurrentHolderUtil.getCurrent());
        return Result.success(null);
    }


}
