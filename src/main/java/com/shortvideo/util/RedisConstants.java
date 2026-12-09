package com.shortvideo.util;

public class RedisConstants {
    // 用户签到key
    public static final String USER_SIGN_KEY = "user:sign:";
    //视频是否存在前缀
    public static final String VIDEO_EXISTS_PREFIX = "video:exists:";
    //视频播放量前缀
    public static final String VIEW_KEY_PREFIX = "video:views:";
    //视频播放量sessionKey
    public static final String VIEW_SESSION_KEY = "view:session:";
    //视频播放量 用户/设备30s内未重复
    public static final String VIEW_DEDUP_USER = "view:dedup:user:";
    public static final String VIEW_DEDUP_DEVICE = "view:dedup:device:";
    //视频播放量 用户/设备60s限流
    public static final String VIEW_RATE_USER = "view:rate:user:";
    public static final String VIEW_RATE_DEVICE = "view:rate:device:";
    //用户是否存在前缀
    public static final String USER_EXISTS_PREFIX = "user:exists:";
    //群聊是否存在前缀
    public static final String GROUP_EXISTS_PREFIX = "group:exists:";
    //用户举报幂等前缀(同一用户 10 分钟内不能重复举报同一对象)
    public static final String REPORT_DEDUP_PREFIX = "report:dedup:";
    //用户举报限流前缀(单用户每分钟最多 5 次举报)
    public static final String REPORT_RATE_PREFIX = "report:rate:";

    //判断用户账号状态与处罚时间
    public static final String USER_PUNISHMENT_PREFIX = "user:punishment:";

    //推荐算法系统
    //全局热度榜：ZSET，member=videoId，score=热度分，由 HotScoreTask 每5分钟刷新
    public static final String FEED_HOT_KEY = "feed:hot";
    //单个用户的推荐结果池缓存前缀（key: feed:rec:{userId} 未登录用 guest 替代 userId）
    public static final String FEED_REC_PREFIX = "feed:rec:";

    //联想词模块
    public static final String SUGGEST_PREFIX_KEY = "suggest:prefix:";
    // 热搜榜：ZSET，member=keyword，score=累计搜索量，由 SearchHotTask 定时聚合
    public static final String SEARCH_HOT_KEY = "search:hot";
    //个人搜索历史前缀（key: search:history:{userId}，ZSET，member=keyword，score=时间戳
    public static final String SEARCH_HISTORY_PREFIX = "search:history:";
    //搜索限流 防止大量空请求打到数据库
    public static final String SEARCH_RATE_PREFIX = "search:rate:user:";

    //改进后用来校验是否是上传用户的视频
    public static final String UPLOAD_OWNER_PREFIX = "upload:owner:";


    //AI助手：同一用户同时只能有一条流
    public static final String AI_CHAT_LOCK_PREFIX = "ai:chat:lock:";
    //AI助手：会话热窗口(list 最近20条原文带ID)
    public static final String AI_MEM_WINDOW_PREFIX = "ai:mem:win:";

    // AI 文案任务进度
    public static final String AI_TASK_STREAM_PREFIX = "ai:task:stream:";

    // AI回答事件流：
    public static final String AI_STREAM_PREFIX = "ai:stream:";
    // 某个事件流的自增序号
    public static final String AI_STREAM_SEQ_PREFIX = "ai:stream:seq:";
    // 分片上传会话 hash：video:upload:sess:{uploadId}
    public static final String UPLOAD_SESS_PREFIX = "video:upload:sess:";

    // 双token refreshToken白名单
    public static final String AUTH_REFRESH_PREFIX = "auth:rt:";
}
