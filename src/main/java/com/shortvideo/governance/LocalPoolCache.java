package com.shortvideo.governance;


import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

//推荐池的进程内兜底缓存：redis挂时暂时顶上
// 只存"算好的 id 列表"，不存视频内容 —— 内容还是要走 MySQL 查，那部分本来就是好的。
//  TTL 比 Redis 那份（60 秒）长：重建推荐池要打 6~7 条 SQL Redis 已经挂了的时候不适合把压力全压到数据库上
@Component
@Slf4j
public class LocalPoolCache {
    private static final long TTL_MILLS = 5 * 60 * 1000L;
    //上限 游客流量不能把内存打垮 超了整体清空
    private static final int MAX_KEYS = 2000;

    private static class Entry{
        List<Long> ids;
        long expireAt;
    }
    private final Map<String,Entry> cache = new ConcurrentHashMap<>();

    public List<Long> get(String key){
        Entry e = cache.get(key);
        if(e == null){
            return null;
        }
        long now = System.currentTimeMillis();
        if(now > e.expireAt) {
            cache.remove(key);
            return null;
        }
        return e.ids;
    }

    public void put(String key,List<Long> ids){
        if(ids == null || ids.isEmpty()){
            return;
        }
        if(cache.size() >= MAX_KEYS){
            cache.clear();
        }
        Entry e = new Entry();
        e.ids = new ArrayList<>(ids);
        e.expireAt = System.currentTimeMillis() + TTL_MILLS;
        cache.put(key, e);
    }
}
