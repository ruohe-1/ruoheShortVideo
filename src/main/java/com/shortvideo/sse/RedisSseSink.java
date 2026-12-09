package com.shortvideo.sse;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.shortvideo.util.RedisConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.Limit;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

//写进 Redis Stream 每个事件先 INCR 拿一个全局递增序号，再用 XADD 追加 —— 序号就是前端的断点位置。
// 注意：XADD 要求新 ID 严格大于最后一条，序号一旦回退（seq key 被清、老数据是用 * 写的） 就会报 "equal or smaller than the target stream top item"，所以这里做了自愈重试。
@Slf4j
@RequiredArgsConstructor
public class RedisSseSink implements SseSink {

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final String key;
    private final long ttlSeconds;
    private final long maxLen;

    @Override
    public void send(String event, Object data) {
        try{
            sendRaw(event, objectMapper.writeValueAsString(data));
        }catch (Exception e){
            log.debug("[ai] 事件序列化失败 event={}", event, e);
        }
    }

    @Override
    public void sendRaw(String event, String json) {
       try{
           String seqKey = RedisConstants.AI_STREAM_SEQ_PREFIX  + key;
           Long seq = stringRedisTemplate.opsForValue().increment(seqKey);
           if(seq == null){
               return;
           }
           Map<String,String> fields = new LinkedHashMap<>();
//           fields.put("s",String.valueOf(seq)); // seq 在这
           fields.put("e",event);
           fields.put("d",json);
           // 消息id错位时 自愈
           long id = seq;
           try {
               append(fields,id);

           }catch (Exception conflict){
               //Id 冲突： Stream 里已经有更大的 ID（早期用 * 自动生成过毫秒级 ID，或 seq key 被清过）
               // 把序号抬到比最后一条更大 再写一次 抬完 ID 和 s 仍然相等，续传游标语义不变
               long floor = lastIdMills();
               if(floor <= 0){
                   throw conflict; // 不是 ID 冲突（Redis 真挂了），交给外层 warn
               }
               long bumped = Math.max(seq,floor+1);
               if(bumped > seq){
                   stringRedisTemplate.opsForValue().increment(seqKey,bumped - seq);// 把计数器补齐 避免下次来的时候又出错
               }
               id = bumped;
               append(fields,id);
               log.info("[ai] 事件流 ID 冲突已自愈 key={} 新序号={}", key, id);
           }
//           // 显式指定 ID 这样redis里的id和前端拿到的seq 是同一套数字 续传时直接从 "<from>-0" 往后读，不用扫历史
//           stringRedisTemplate.opsForStream().add(StreamRecords.mapBacked(fields).withStreamKey(key)
//                   .withId(RecordId.of(seq,0)));

           // 近似裁剪 只保留最近maxLen条 长回答不会把redis撑爆
           stringRedisTemplate.opsForStream().trim(key, maxLen);
           stringRedisTemplate.expire(key, Duration.ofSeconds(ttlSeconds));
           stringRedisTemplate.expire(seqKey, Duration.ofSeconds(ttlSeconds));
       }catch (Exception e){
           // Redis 挂了：生成照样继续，只是这次没人能续传
           log.warn("[ai] 写事件流失败 key={} event={}", key, event, e);
       }
    }


    // 写入 Redis Stream 字段 s 与 Stream ID 的毫秒部分保持一致
    private void append(Map<String, String> fields, long id) {
        Map<String,String> copy = new LinkedHashMap<>(fields);
        copy.put("s", String.valueOf(id));
        stringRedisTemplate.opsForStream().add(StreamRecords.mapBacked(copy).withStreamKey(key)
                .withId(RecordId.of(id, 0)));
    }

    // 获取 Redis Stream 中最后一条消息的 ID 的毫秒部分
    private long lastIdMills() {
        try{
            List<MapRecord<String,Object,Object>> tail = stringRedisTemplate.opsForStream()
                    .reverseRange(key, Range.unbounded(), Limit.limit().count(1));
            if(tail == null || tail.isEmpty()){
                return 0;
            }
            return tail.get(0).getId().getTimestamp();
        }catch (Exception e){
            log.warn("[ai] 获取事件流最后一条消息的 ID 失败 key={}", key, e);
            return 0;
        }
    }
}
