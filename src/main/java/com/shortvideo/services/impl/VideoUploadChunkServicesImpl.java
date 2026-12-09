package com.shortvideo.services.impl;

import com.aliyun.oss.model.PartETag;
import com.shortvideo.pojo.vo.video.VideoUploadInitVO;
import com.shortvideo.pojo.vo.video.VideoUploadVO;
import com.shortvideo.services.VideoServices;
import com.shortvideo.services.VideoUploadChunkServices;
import com.shortvideo.util.AliyunOSSperator;
import com.shortvideo.util.CurrentHolderUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Duration;
import java.util.*;

import com.shortvideo.util.RedisConstants;
import org.springframework.web.multipart.MultipartFile;

@Service
@Slf4j
public class VideoUploadChunkServicesImpl implements VideoUploadChunkServices {
    // 分片会话TTL 24小时 每次上报就刷新TTL
    private static final Duration SESSION_TTL = Duration.ofHours(24);
    // 触发分片的阈值内存大小 小于的直接走老接口
    private static final long SINGLE_MODE_MAX = 8L * 1024 * 1024; // 8MB
    // 分片大小阈值
    private static final long MIN_CHUNK = 100L * 1024; // 100KB OSS 要求除最后一片外每片 >= 100KB
    private static final long MAX_CHUNK = 10L * 1024 * 1024; // 10MB

    private static final long MAX_FILE = 2L * 1024 * 1024 * 1024; // 2GB
    @Autowired
    private AliyunOSSperator aliyunOSSperator;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private VideoServices videoServices;

    private String key(String uploadId) {
        return RedisConstants.UPLOAD_SESS_PREFIX + uploadId;
    }

    @Override
    public Map<String, Object> init(String fileName, long size, long chunkSize, String md5) {
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            throw new RuntimeException("用户未登录");
        }
        if(size <= 0){
            throw new RuntimeException("文件大小不能为空");
        }
        if(size > MAX_FILE){
            throw new RuntimeException("单个文件不能超过 2GB");
        }
        Map<String,Object> res = new HashMap<>();
        if(size < SINGLE_MODE_MAX){
            res.put("mode","single");
            return res;
        }
        long cs = chunkSize <= 0 ? 5L * 1024 * 1024 : chunkSize;
        cs = Math.min(Math.max(MIN_CHUNK,cs),MAX_CHUNK); // 钳制在 100KB ~ 10MB
        int total = (int) ((size + cs - 1)/cs); // 向上取整写法 n+m-1/m

        String uploadId = UUID.randomUUID().toString().replace("-","");
        String objectName = aliyunOSSperator.buildObjectName(fileName);
        String ossUploadId = aliyunOSSperator.initMultipart(objectName, guessContentType(fileName));
        // 存放记录到redis中
        Map<String,String> sess = new HashMap<>();
        sess.put("userId",userId.toString());
        sess.put("fileName",fileName == null ? "": fileName);
        sess.put("size",String.valueOf(size));
        sess.put("chunkSize",String.valueOf(cs));
        sess.put("totalChunks",String.valueOf(total));
        sess.put("objectName",objectName);
        sess.put("ossUploadId",ossUploadId);
        sess.put("md5",md5 == null ? "": md5);
        sess.put("createdTime",String.valueOf(System.currentTimeMillis()));
        stringRedisTemplate.opsForHash().putAll(key(uploadId), sess);
        stringRedisTemplate.expire(key(uploadId), SESSION_TTL);

        res.put("mode","chunk");
        res.put("uploadId",uploadId);
        res.put("chunkSize",cs);
        res.put("totalChunks",total);
        res.put("uploaded", List.of());
        return res;
    }


    // 猜测文件类型
    private String guessContentType(String fileName) {
        if(fileName == null){
            return null;
        }
        String n = fileName.toLowerCase();
        if(n.endsWith(".mp4")) return "video/mp4";
        if(n.endsWith(".avi")) return "video/avi";
        if(n.endsWith(".mkv")) return "video/mkv";
        if(n.endsWith(".mov")) return "video/quicktime";
        if(n.endsWith(".flv")) return "video/x-flv";
        if(n.endsWith(".mpeg")) return "video/mpeg";
        if(n.endsWith(".mpg")) return "video/mpeg";
        if(n.endsWith(".wmv")) return "video/x-ms-wmv";
        if(n.endsWith(".webm")) return "video/webm";
        return null;
    }

    // 上传分块
    @Override
    public Map<String, Object> uploadChunk(String uploadId, int chunkIndex, MultipartFile file) {
        Long userId = CurrentHolderUtil.getCurrent();
        Map<Object,Object> sess = loadSession(uploadId, userId);

        int total = Integer.parseInt((String) sess.get("totalChunks"));
        long cs = Long.parseLong((String) sess.get("chunkSize"));
        if(chunkIndex < 0 || chunkIndex >= total) throw new RuntimeException("分片序号越界");
        if(file == null || file.isEmpty()) throw new RuntimeException("分片文件不能为空");
        if(file.getSize() > cs) throw new RuntimeException("分片超过约定的 chunkSize");

        String objectName = (String) sess.get("objectName");
        String ossUploadId = (String) sess.get("ossUploadId");

        // 判断是否上传过 （前端重试/续传时会重复请求）
        Object exist = stringRedisTemplate.opsForHash().get(key(uploadId),"part:"+chunkIndex);
        if(exist != null){
            return Map.of("index", chunkIndex, "received", true);
        }
        PartETag etag;
        try (InputStream in = file.getInputStream()){ // OSS 的 partNumber 从 1 开始
            etag = aliyunOSSperator.uploadPart(objectName, ossUploadId, chunkIndex+1, in, file.getSize());
        }catch (Exception e){
            log.error("[upload] 分片上传失败 uploadId={} index={}", uploadId, chunkIndex, e);
            throw new RuntimeException("分片上传失败，请重试");
        }
        // 记录上传的分块
        stringRedisTemplate.opsForHash().put(key(uploadId), "part:"+chunkIndex, etag.getETag());
        // 刷新会话 ttl
        stringRedisTemplate.expire(key(uploadId), SESSION_TTL);
//        Long done = stringRedisTemplate.opsForHash().size(key(uploadId));
        long uploaded = stringRedisTemplate.opsForHash().keys(key(uploadId)).stream()
                .filter(k -> String.valueOf(k).startsWith("part:"))
                .count();
        return Map.of("index", chunkIndex, "received", true,
                "uploadedCount", uploaded);   // 9 是会话固定字段数 (上面字段)
    }

    // 上传状态
    @Override
    public Map<String, Object> status(String uploadId) {
        Long userId = CurrentHolderUtil.getCurrent();
        Map<Object,Object> sess = loadSession(uploadId, userId);

        List<Integer> uploaded = new ArrayList<>();
        for(Object k : sess.keySet()){ // 遍历会话字段
            String field = (String) k;
            // 如果是分块字段则记录
            if (field.startsWith("part:")) uploaded.add(Integer.parseInt(field.substring(5)));
        }
        Collections.sort(uploaded);

        Long ttl = stringRedisTemplate.getExpire(key(uploadId));
        // -1 表示 key 没有过期时间、-2 表示 key 不存在，前端的“剩余时间”会显示成负数
        long expire = (ttl != null && ttl > 0) ? System.currentTimeMillis() + ttl * 1000 : 0L;
        return Map.of(
                "uploadId", uploadId,
                "totalChunks", Integer.parseInt((String) sess.get("totalChunks")),
                "chunkSize", Long.parseLong((String) sess.get("chunkSize")),
                "uploaded", uploaded,
                "expireAt", expire
        );
    }

    // 完成上传
    @Override
    public VideoUploadInitVO complete(String uploadId, Integer duration) {
        Long userId = CurrentHolderUtil.getCurrent();
        Map<Object,Object> sess = loadSession(uploadId, userId);

        int total = Integer.parseInt((String) sess.get("totalChunks"));
        String objectName = (String) sess.get("objectName");
        String ossUploadId = (String) sess.get("ossUploadId");

        //
        TreeMap<Integer, String> parts = new TreeMap<>();
        for(Map.Entry<Object,Object> entry : sess.entrySet()){
            String field = (String) entry.getKey();
            if(field.startsWith("part:")){
                parts.put(Integer.parseInt(field.substring(5)), (String) entry.getValue());
            }
        }
        // 判断是否缺页 缺页就不合 让前端补传
        if(parts.size() != total){
            List<Integer> missing =new ArrayList<>();
            for(int i = 0; i<total;i++) if(!parts.containsKey(i)) missing.add(i);
            throw new RuntimeException("还有 " + missing.size() + " 片没传完：" + missing.subList(0, Math.min(10, missing.size())));
        }
        List<PartETag> eTags = new ArrayList<>();
        for(Map.Entry<Integer, String> entry : parts.entrySet()){
            eTags.add(new PartETag(entry.getKey() + 1, entry.getValue())); // partNumber 从 1 开始，顺序必须升序
        }
        String url = aliyunOSSperator.completeMultipart(objectName, ossUploadId, eTags);
        stringRedisTemplate.delete(key(uploadId));
        log.info("[upload] 合片完成 userId={} object={} parts={} url={}", userId, objectName, total, url);
        return videoServices.onFileReady(url, duration,userId);
    }

    // 放弃上传
    @Override
    public void abort(String uploadId) {
        Long userId = CurrentHolderUtil.getCurrent();
        Map<Object,Object> sess;
        try {
            sess = loadSession(uploadId, userId);
        }catch (Exception e) {
            return;   // 会话本来就没/不是你的，什么都不用做
        }
        aliyunOSSperator.abortMultipart((String) sess.get("objectName"), (String) sess.get("ossUploadId"));
        stringRedisTemplate.delete(key(uploadId));
    }


    private Map<Object,Object> loadSession(String uploadId,Long userId){
        if(uploadId == null || uploadId.isBlank()) throw new RuntimeException("uploadId 不能为空");
        Map<Object,Object> sess = stringRedisTemplate.opsForHash().entries(key(uploadId));
        if(sess.isEmpty()) throw new RuntimeException("上传会话不存在或已过期，请重新上传");
        if(userId == null || !userId.toString().equals(sess.get("userId"))) throw new RuntimeException("上传会话不存在或已过期，请重新上传");
        return sess;
    }
}
