create table video_ai_audit
(
    id           bigint auto_increment
        primary key,
    video_id     bigint                                not null comment '视频id',
    verdict      varchar(16)                           not null comment 'pass=通过 review=存疑 block=违规',
    category     varchar(32)                           null comment '违规类型：涉政/涉黄/广告/其他/无',
    reason       varchar(512)                          null comment '模型给出的理由',
    raw_content  text                                  null comment '模型原始返回（调试用，必留）',
    model        varchar(32) default 'qwen-plus'       null,
    created_time datetime    default CURRENT_TIMESTAMP null,
    constraint uk_video_id
        unique (video_id)
)
    comment 'AI预审结果';

create index idx_video_id
    on video_ai_audit (video_id);

INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (1, 6, 'pass', '无', '游戏《明日之后》的正常攻略内容，无违规信息', '{"verdict":"pass","category":"无","reason":"游戏《明日之后》的正常攻略内容，无违规信息","raw_content":null}', 'qwen-plus', '2026-09-16 16:28:26');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (2, 7, 'pass', '无', '内容为游戏《明日之后》的战术教学视频，属于正常的游戏攻略分享，无违规信息。', 'Returning structured response: verdict=\'pass\' category=\'无\' reason=\'内容为游戏《明日之后》的战术教学视频，属于正常的游戏攻略分享，无违规信息。\' raw_content=None', 'qwen3.8-27b', '2026-09-19 23:47:32');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (3, 8, 'pass', '无', '内容为游戏《明日之后》的正常玩法展示，无违规信息。', 'Returning structured response: verdict=\'pass\' category=\'无\' reason=\'内容为游戏《明日之后》的正常玩法展示，无违规信息。\' raw_content=None', 'qwen3.8-27b', '2026-10-12 19:51:13');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (4, 10, 'pass', '无', '标题为普通的动漫角色互动提问，描述为空，未发现涉政、涉黄、广告或其他违规内容。', 'Returning structured response: verdict=\'pass\' category=\'无\' reason=\'标题为普通的动漫角色互动提问，描述为空，未发现涉政、涉黄、广告或其他违规内容。\' raw_content=None', 'qwen3.8-27b', '2026-10-14 19:57:41');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (5, 20, 'pass', '无', '标题“海边”为正常场景描述，无违规信息。', 'Returning structured response: verdict=\'pass\' category=\'无\' reason=\'标题“海边”为正常场景描述，无违规信息。\' raw_content=None', 'qwen3.8-27b', '2026-10-21 08:37:16');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (6, 21, 'review', '其他', '审核异常:could not convert string to float: \'\'', null, 'qwen3.8-27b', '2026-10-25 14:47:28');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (7, 23, 'review', '其他', '审核异常:could not convert string to float: \'\'', '', 'qwen3.8-27b', '2026-10-25 15:22:52');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (8, 24, 'review', '其他', '审核异常:Falconsai/nsfw_image_detection does not appear to have a file named pytorch_model.bin or model.safetensors.', '', 'qwen3.8-27b', '2026-10-25 15:27:47');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (9, 25, 'review', '其他', '审核异常:(NotFound) OneDnnContext does not have the input Filter.
  [Hint: Expected it != inputs_name_.end(), but received it == inputs_name_.end().] (at ..\\paddle\\phi\\backends\\onednn\\onednn_context.cc:345)
  [operator < fused_conv2d > error]', '', 'qwen3.8-27b', '2026-10-25 15:38:31');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (10, 26, 'review', '其他', '审核异常:Must have exactly one of create/read/write/append mode and at most one plus', '', 'qwen3.8-27b', '2026-10-25 15:42:02');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (11, 27, 'review', '其他', '审核异常:No api key provided. You can set by dashscope.api_key = your_api_key in code, or you can set it via environment variable DASHSCOPE_API_KEY= your_api_key. You can store your api key to a file, and use dashscope.api_key_file_path=api_key_file_path in code, or you can set api key file path via environment variable DASHSCOPE_API_KEY_FILE_PATH, You can call save_api_key to api_key_file_path or default path(~/.dashscope/api_key).', '', 'qwen3.8-27b', '2026-10-25 15:48:37');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (12, 28, 'review', '其他', '审核异常:(\'Connection aborted.\', ConnectionResetError(10054, \'远程主机强迫关闭了一个现有的连接。\'))', '', 'qwen3.8-27b', '2026-10-25 15:51:19');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (13, 29, 'review', '其他', '审核异常:(\'Connection aborted.\', ConnectionResetError(10054, \'远程主机强迫关闭了一个现有的连接。\'))', '', 'qwen3.8-27b', '2026-10-25 15:59:00');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (14, 30, 'review', '其他', '审核异常:Qwen-VL 调用失败: status=401, code=InvalidApiKey', '', 'qwen3.8-27b', '2026-10-25 16:03:21');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (15, 31, 'review', '其他', '审核异常:Qwen-VL 调用失败: status=404, code=InvalidParameter', '', 'qwen3.8-27b', '2026-10-25 16:08:59');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (16, 32, 'review', '其他', '审核异常:Qwen-VL 调用失败: status=404, code=InvalidParameter', '', 'qwen3.8-27b', '2026-10-25 16:11:00');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (17, 33, 'review', '其他', '审核异常:Qwen-VL 调用失败: status=404, code=Unknown', '', 'qwen3.8-27b', '2026-10-25 16:14:38');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (18, 34, 'review', '其他', '审核异常:Qwen-VL 调用失败: status=403, code=Unknown', '', 'qwen3.8-27b', '2026-10-25 16:16:06');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (19, 35, 'review', '其他', '审核异常:Error code: 404 - {\'error\': {\'message\': \'Model not exist.\', \'type\': \'invalid_request_error\', \'param\': None, \'code\': \'model_not_found\'}, \'id\': \'chatcmpl-a314d508-ab3b-9d7c-9812-facebc8f4665\', \'request_id\': \'a314d508-ab3b-9d7c-9812-facebc8f4665\'}', '', 'qwen3.8-27b', '2026-10-25 16:18:22');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (20, 36, 'review', '其他', '审核异常:Qwen-VL 调用失败: status=404, code=InvalidParameter, message=Model not exist.', '', 'qwen3.8-27b', '2026-10-25 16:23:55');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (21, 37, 'review', '其他', '审核异常:Qwen-VL 调用失败: status=403, code=AllocationQuota.FreeTierOnly, message=Free quota exhausted. To continue accessing the model on a paid basis, please add funds or disable the "use free tier only" mode in the management console.', '', 'qwen3.8-27b', '2026-10-25 16:25:10');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (22, 38, 'review', '其他', '审核异常:Qwen-VL 调用失败: status=403, code=AllocationQuota.FreeTierOnly, message=Free quota exhausted. To continue accessing the model on a paid basis, please add funds or disable the "use free tier only" mode in the management console.', '', 'qwen3.8-27b', '2026-10-25 16:29:35');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (23, 39, 'review', '其他', '审核异常:Qwen-VL 调用失败: status=403, code=AllocationQuota.FreeTierOnly, message=Free quota exhausted. To continue accessing the model on a paid basis, please add funds or disable the "use free tier only" mode in the management console.', '', 'qwen3.8-27b', '2026-10-25 16:41:39');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (24, 40, 'pass', '无', '视频内容为人物自拍，无违规元素。', '{"verdict": "pass", "category": "无", "reason": "视频内容为人物自拍，无违规元素。"}', 'qwen3.8-27b', '2026-10-25 16:53:37');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (25, 41, 'pass', '无', '视频展示的是自然风光和传统建筑，无涉及政治、色情、暴力、广告或低俗内容。', '{"verdict": "pass", "category": "无", "reason": "视频展示的是自然风光和传统建筑，无涉及政治、色情、暴力、广告或低俗内容。"}', 'qwen3.8-27b', '2026-10-25 17:58:56');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (26, 43, 'review', '无', '内容为居家自拍，无违规元素。', '{"verdict": "review", "category": "无", "reason": "内容为居家自拍，无违规元素。"}', 'qwen3.8-27b', '2026-11-01 15:48:05');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (27, 44, 'review', '无', '视频内容为人物穿着展示，未包含政治敏感、低俗或广告等违规元素。', '{"verdict": "review", "category": "无", "reason": "视频内容为人物穿着展示，未包含政治敏感、低俗或广告等违规元素。"}', 'qwen3.8-27b', '2026-11-01 16:02:22');
INSERT INTO ruohevideo.video_ai_audit (id, video_id, verdict, category, reason, raw_content, model, created_time) VALUES (28, 45, 'pass', '无', '视频内容为教室内的学习场景，无涉政、涉黄、暴力、广告或低俗内容。', '{"verdict": "pass", "category": "无", "reason": "视频内容为教室内的学习场景，无涉政、涉黄、暴力、广告或低俗内容。"}', 'qwen3.8-27b', '2026-11-01 16:16:38');
