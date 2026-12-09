package com.shortvideo.sse;


import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.connection.stream.StreamReadOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

// AI回答的事件总线 生成端写、HTTP 端读，两边只靠 key 联系
@Slf4j
@Service
@RequiredArgsConstructor
public class SseBus {
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${ai.stream.ttl-seconds:1800}")
    private long ttlSeconds;

    @Value("${ai.stream.max-len:2000}")
    private long maxLen;

    // 一条事件：redisId 是 Stream 的 0-0 式 id，seq 是我们自己的递增序号
    public record Entry(String redisId, long seq, String event, String json) {
    }

    public SseSink sink(String key){
        return new RedisSseSink(stringRedisTemplate,objectMapper,key,ttlSeconds,maxLen);
    }

    // 从lastId之后读一批事件
    //  blockMillis > 0 时用 XREAD BLOCK 阻塞等待新事件，没事件就返回空列表
    public List<Entry> read(String key, String lastId){
        // 先净化 ID
        String safe = safeId(lastId);
        StreamReadOptions options = StreamReadOptions.empty().count(200);

        List<MapRecord<String, Object, Object>> recordRows;
        try{
            recordRows = stringRedisTemplate.opsForStream()
                    .read(options, StreamOffset.create(key, ReadOffset.from(safe)));
            if(recordRows == null || recordRows.isEmpty()){
                return List.of();
            }
        }catch (Exception e){
            log.warn("[ai] 读取事件流失败 key={}", key, e);
            return List.of();   // 当成"暂时没有新事件"，靠上层 ping 保活
        }
        List<MapRecord<String,String,String>> records = recordRows.stream()
                .map(record -> {
                    Map<String,String> stringMap = record.getValue().entrySet().stream()
                            .collect(Collectors.toMap(
                                    entry -> entry.getKey().toString(),
                                    entry -> entry.getValue().toString()
                            ));
                    return MapRecord.create(Objects.requireNonNull(record.getStream()), stringMap);
                }).toList();

        if(records == null || records.isEmpty())
            return List.of();
        List<Entry> list = new ArrayList<>(records.size());
        for(MapRecord<String,String,String> record : records){
            Map<String,String> value = record.getValue();
            list.add(new Entry(record.getId().toString(),parseLong(value.get("s")), value.get("e"), value.get("d")));
        }
        return list;
    }

    // xread 的id只接受 "毫秒-序号"形式
    // $ 只要新事件 > 是消费者组专用 * 是xadd专用的自动id
    // 上面都不能进 XREAD，遇到就退回头部
    private String safeId(String lastId) {
        if(lastId == null || lastId.isEmpty()) return "0-0";
        String id = lastId.trim();
        if(id.equals("$") || id.equals("*") || "+".equals(id) || "-".equals(id) || ">".equals(id)){
            return "0-0";
        }
        if (!id.matches("\\d+(-\\d+)?")) {
            log.warn("[ai] 非法 stream id，退回 0-0：{}", id);
            return "0-0";
        }
        return id.contains("-") ? id : id+"-0";
    }

    // 生成结束后把 key 的存活时间缩短，避免它赖到 30 分
    public void finish(String key){
        try {
            stringRedisTemplate.expire(key, Duration.ofSeconds(60));
        } catch (Exception e) {
            log.debug("[ai] 收尾事件流失败 key={}", key);
        }
    }

    // 解析 long 值，失败时返回 0
    private long parseLong(String s) {
        try {
            return s == null ? 0 : Long.parseLong(s);
        }catch (NumberFormatException e) {
            return 0;
        }
    }

}
