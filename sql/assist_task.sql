create table assist_task
(
    id            bigint auto_increment comment '主键'
        primary key,
    task_id       varchar(36)                           not null comment '业务任务ID（UUID）',
    user_id       bigint                                null comment '用户ID（可选，后续做权限用）',
    video_url     varchar(1024)                         not null comment 'OSS 视频地址',
    video_id      bigint                                null comment '任务对应视频id',
    status        varchar(20) default 'PENDING'         not null comment '状态：PENDING/PROCESSING/SUCCESS/FAILED',
    max_retries   int         default 2                 null comment '最大重试次数',
    request_json  json                                  null comment '创建任务时的请求参数快照',
    result_json   json                                  null comment 'AI 返回的最终结果（title_draft、description_draft、tags 等）',
    core_text     text                                  null comment '视频核心文本（OCR+VLM 压缩），RAG 索引用',
    fail_reason   text                                  null comment '失败原因',
    progress      tinyint     default 0                 null comment '进度百分比 0-100',
    progress_msg  varchar(100)                          null comment '当前进度文案',
    created_time  datetime    default CURRENT_TIMESTAMP not null comment '创建时间',
    updated_time  datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    finished_time datetime                              null comment '任务结束时间',
    constraint uk_task_id
        unique (task_id)
)
    comment 'AI文案辅助任务表';

create index idx_status_created_at
    on assist_task (status, created_time);

create index idx_user_id_created_at
    on assist_task (user_id, created_time);

INSERT INTO ruohevideo.assist_task (id, task_id, user_id, video_url, video_id, status, max_retries, request_json, result_json, core_text, fail_reason, progress, progress_msg, created_time, updated_time, finished_time) VALUES (1, '1f69afbb-7ca2-48cb-9a33-2d575c535093', 7, 'https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/11/6647beb3fb0a49d2828653e2ca57b6cd.mp4', null, 'PROCESSING', 2, '{"taskId": null, "userId": 7, "videoUrl": "https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/11/6647beb3fb0a49d2828653e2ca57b6cd.mp4"}', '{"tags": ["自拍", "居家场景", "日常穿搭", "镜子前"], "style": "其他", "is_pass": true, "retry_count": 0, "title_draft": ["镜子前随手一拍，居家日常穿搭记录", "居家场景下的自拍，分享今日日常穿搭", "站在镜子前，捕捉居家自拍的日常穿搭", "日常穿搭灵感：在镜子前的居家自拍时刻", "居家场景里的镜子前自拍，看看日常穿搭"], "review_score": 9.0, "is_forced_pass": false, "targetAudience": null, "rule_engine_msg": "", "rule_engine_pass": true, "description_draft": "随手一拍，记录居家日常。镜前整理发型，这套穿搭真的舒服又自在。"}', null, null, 80, '正在进行合规校验', '2026-11-01 15:44:03', '2026-11-01 15:45:02', '2026-11-01 15:44:24');
INSERT INTO ruohevideo.assist_task (id, task_id, user_id, video_url, video_id, status, max_retries, request_json, result_json, core_text, fail_reason, progress, progress_msg, created_time, updated_time, finished_time) VALUES (2, 'd48497b7-3336-4240-abb1-7019ca759daa', 7, 'https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/11/2a1cfdf3e52741a9b116bd851d954cb4.mp4', null, 'PROCESSING', 2, '{"taskId": null, "userId": 7, "videoUrl": "https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/11/2a1cfdf3e52741a9b116bd851d954cb4.mp4"}', '{"tags": ["户外骑行", "灰色运动内衣", "蓝色牛仔裤", "摩托车日常", "休闲穿搭"], "style": "其他", "is_pass": true, "retry_count": 0, "title_draft": ["日常休闲：灰色运动内衣与蓝色牛仔裤的户外搭配", "骑着摩托车，感受户外日常休闲的自在时光", "户外日常休闲，灰色运动内衣配蓝色牛仔裤刚刚好", "蓝色牛仔裤和灰色运动内衣，摩托车出行的舒适选择", "户外骑行日常休闲，灰色运动内衣与蓝色牛仔裤的默契"], "review_score": 7.5, "is_forced_pass": false, "targetAudience": null, "rule_engine_msg": "", "rule_engine_pass": true, "description_draft": "风在耳边呼啸，心情瞬间自由。灰色运动内衣搭配蓝色牛仔裤，骑上摩托享受户外的惬意时光，简单又自在。"}', null, null, 80, '正在进行合规校验', '2026-11-01 16:00:30', '2026-11-01 16:01:30', '2026-11-01 16:00:50');
INSERT INTO ruohevideo.assist_task (id, task_id, user_id, video_url, video_id, status, max_retries, request_json, result_json, core_text, fail_reason, progress, progress_msg, created_time, updated_time, finished_time) VALUES (3, '36e92cfe-50b3-49a2-8f2b-730d70c1fda9', 7, 'https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/11/ac2286b8d1624a31a5b9b99a5233d472.mp4', null, 'PROCESSING', 2, '{"taskId": null, "userId": 7, "videoUrl": "https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/11/ac2286b8d1624a31a5b9b99a5233d472.mp4"}', '{"tags": ["校园生活", "教室日常", "学生状态", "安静氛围"], "style": "其他", "is_pass": true, "retry_count": 0, "title_draft": ["教室日常：那些被安静氛围治愈的瞬间", "校园生活里，学生状态在静谧中悄然沉淀", "捕捉教室日常，感受学生状态的安静氛围", "安静氛围下的校园生活，记录真实的学生状态", "教室日常中的安静氛围，折射出学生的专注"], "review_score": 8.5, "is_forced_pass": false, "targetAudience": null, "rule_engine_msg": "", "rule_engine_pass": true, "description_draft": "阳光洒在课桌上，时间仿佛静止。教室里只有笔尖划过纸张的沙沙声，捕捉学生专注学习的静谧瞬间，感受校园独有的治愈氛围。"}', null, null, 80, '正在进行合规校验', '2026-11-01 16:14:22', '2026-11-01 16:15:21', '2026-11-01 16:14:35');
INSERT INTO ruohevideo.assist_task (id, task_id, user_id, video_url, video_id, status, max_retries, request_json, result_json, core_text, fail_reason, progress, progress_msg, created_time, updated_time, finished_time) VALUES (4, 'ffb57b92-2dc9-4849-840a-14831db1e590', 7, 'https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/11/6a0bdb5b1fa349b5ba10b1c2ff26f00b.mp4', null, 'SUCCESS', 2, '{"taskId": null, "userId": 7, "videoUrl": "https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/11/6a0bdb5b1fa349b5ba10b1c2ff26f00b.mp4"}', '{"tags": ["金色服装", "华丽走廊", "夜景城市", "静谧氛围"], "style": "情绪", "is_pass": true, "retry_count": 0, "title_draft": ["金色服装下，我在静谧氛围里独自沉醉", "华丽走廊尽头，夜景城市藏着我的孤独", "夜色温柔，金色服装映出心底的静谧", "漫步华丽走廊，感受城市夜景的静谧", "金色服装微光，点亮了静谧氛围的心"], "review_score": 9.0, "is_forced_pass": false, "targetAudience": null, "rule_engine_msg": "", "rule_engine_pass": true, "description_draft": "夜色温柔，她身着金色华服伫立走廊。身后是璀璨城市灯火，静谧中透着高级感，这一刻的从容与优雅，足以定格时光。"}', null, null, 100, '生成完成', '2026-11-01 19:24:25', '2026-11-01 19:24:46', '2026-11-01 19:24:46');
