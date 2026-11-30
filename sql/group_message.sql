create table group_message
(
    id           bigint auto_increment comment '群聊消息表主键ID'
        primary key,
    group_id     bigint                             not null comment '群聊ID',
    sender_id    bigint                             not null comment '发送者ID',
    type         tinyint  default 1                 null comment '消息类型：1-文本 2-图片 3-语音 4-视频',
    content      varchar(500)                       null comment '消息内容',
    is_recalled  tinyint  default 0                 null comment '状态：1-已发送 2-撤回',
    updated_time datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP comment '更新时间',
    created_time datetime default CURRENT_TIMESTAMP null comment '创建时间(发送时间)'
);

create index idx_group_time
    on group_message (group_id asc, id desc);

INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (1, 3, 7, 1, '有人吗', 1, '2026-09-13 16:37:15', '2026-09-13 16:37:16');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (2, 3, 7, 1, '能收到吗', 1, '2026-09-13 16:39:12', '2026-09-13 16:39:13');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (3, 3, 6, 1, '我收到了', 1, '2026-09-13 16:39:22', '2026-09-13 16:39:23');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (4, 3, 8, 1, '我也收到了', 1, '2026-09-13 16:39:35', '2026-09-13 16:39:36');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (5, 3, 7, 2, '/videos/20260913/7_8b5465a8-9912-491f-b3f9-66e38aa9e764.jpg', 1, '2026-09-13 16:39:48', '2026-09-13 16:39:48');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (6, 3, 7, 1, '看不到图片吗', 1, '2026-09-13 16:41:23', '2026-09-13 16:41:23');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (7, 3, 8, 1, '我看到了', 1, '2026-09-13 16:53:33', '2026-09-13 16:53:34');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (8, 3, 8, 2, '/videos/20260913/8_80f76ac8-0dbe-46a6-bcc9-ed38599e974a.png', 1, '2026-09-13 16:53:50', '2026-09-13 16:53:51');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (9, 3, 6, 2, '/videos/20260913/6_e00b32a1-ebc6-447e-affb-f9c007e05df3.png', 1, '2026-09-13 17:02:42', '2026-09-13 17:02:43');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (10, 3, 6, 1, '能看到图片吗', 1, '2026-09-13 17:02:49', '2026-09-13 17:02:49');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (11, 3, 7, 1, '我看到了', 1, '2026-09-13 17:03:00', '2026-09-13 17:03:01');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (12, 3, 7, 2, '/videos/20260913/7_614b0520-8bae-44c8-8e3f-acd22f243837.jpg', 1, '2026-09-13 17:03:06', '2026-09-13 17:03:06');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (13, 3, 8, 1, '我也看到了', 1, '2026-09-13 17:07:30', '2026-09-13 17:07:30');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (14, 3, 7, 1, '能收到吗', 1, '2026-09-20 15:54:44', '2026-09-20 15:54:44');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (15, 3, 7, 1, '1', 1, '2026-09-20 15:55:04', '2026-09-20 15:55:05');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (16, 3, 7, 1, '能收到吗', 1, '2026-09-20 15:55:45', '2026-09-20 15:55:45');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (17, 3, 7, 1, '1', 1, '2026-09-20 15:57:22', '2026-09-20 15:57:23');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (18, 3, 10, 1, '大家好 我是群聊小助手', 1, '2026-09-20 15:57:44', '2026-09-20 15:57:45');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (19, 3, 10, 1, '@群聊小助手 你是谁', 1, '2026-09-20 21:33:44', '2026-09-20 21:33:44');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (20, 3, 6, 1, '1', 1, '2026-09-20 21:34:09', '2026-09-20 21:34:10');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (21, 3, 6, 1, '@群聊小助手 你是谁', 1, '2026-09-20 21:34:23', '2026-09-20 21:34:24');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (22, 3, 6, 1, '@群聊小助手 你是谁', 1, '2026-09-20 21:36:42', '2026-09-20 21:36:42');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (23, 3, 6, 1, '@群聊小助手 你是谁', 1, '2026-09-21 00:21:56', '2026-09-21 00:21:56');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (24, 3, 6, 1, '@群聊小助手 你是谁', 1, '2026-09-21 00:30:16', '2026-09-21 00:30:17');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (25, 3, 10, 1, '模型调用异常:\'NoneType\' object is not iterable', 1, '2026-09-21 00:30:16', '2026-09-21 00:30:17');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (26, 3, 6, 1, '@群聊小助手 你是谁', 1, '2026-09-21 00:41:47', '2026-09-21 00:41:47');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (27, 3, 10, 1, '我是群聊小助手，专门在这里陪大家聊天、解答问题的。有什么想问的或者想聊的，尽管@我就好～', 1, '2026-09-21 00:41:49', '2026-09-21 00:41:49');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (28, 3, 7, 1, '@群聊小助手 你能帮我们做什么呢', 1, '2026-09-21 00:42:31', '2026-09-21 00:42:32');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (29, 3, 10, 1, '我可以帮大家聊天解闷、回答各种问题，或者陪大家聊聊视频里的内容。如果你们想签到，直接说“签到”就行～', 1, '2026-09-21 00:42:33', '2026-09-21 00:42:34');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (30, 3, 7, 1, '@群聊小助手 我想要签到', 1, '2026-09-21 00:42:50', '2026-09-21 00:42:51');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (31, 3, 6, 1, '@群聊小助手 我想要签到', 1, '2026-09-21 01:05:44', '2026-09-21 01:05:45');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (32, 3, 10, 1, '签到结果：true，连续签到天数：1', 1, '2026-09-21 01:05:44', '2026-09-21 01:05:45');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (33, 3, 8, 1, '@群聊小助手 我也想签到', 1, '2026-09-21 18:34:34', '2026-09-21 18:34:35');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (34, 3, 10, 1, '签到结果：true，连续签到天数：1', 1, '2026-09-21 18:34:34', '2026-09-21 18:34:35');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (35, 3, 8, 1, '你好哈哈', 1, '2026-09-21 18:39:27', '2026-09-21 18:39:28');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (36, 3, 8, 1, '@群聊小助手 你好呀小助手', 1, '2026-09-21 18:39:35', '2026-09-21 18:39:36');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (37, 3, 10, 1, '你好呀！很高兴见到你，今天有什么我可以帮你的吗？', 1, '2026-09-21 18:39:39', '2026-09-21 18:39:40');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (38, 3, 7, 5, '{"avatarUrl":"","coverUrl":"","playUrl":"/videos/20260919/708f4e81fac548dc92bd4d200ae60b6d.mp4","userId":7,"username":"ruoruo","videoId":7}', 1, '2026-09-26 22:03:29', '2026-09-26 22:03:29');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (39, 3, 7, 5, '{"avatarUrl":"","coverUrl":"","playUrl":"/videos/20260919/708f4e81fac548dc92bd4d200ae60b6d.mp4","userId":7,"username":"ruoruo","videoId":7}', 1, '2026-09-26 22:05:35', '2026-09-26 22:05:35');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (40, 3, 7, 5, '{"avatarUrl":"","coverUrl":"","playUrl":"/videos/20260919/708f4e81fac548dc92bd4d200ae60b6d.mp4","userId":7,"username":"ruoruo","videoId":7}', 1, '2026-09-26 22:14:05', '2026-09-26 22:14:05');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (41, 3, 7, 5, '{"avatarUrl":"","coverUrl":"","playUrl":"/videos/20260919/708f4e81fac548dc92bd4d200ae60b6d.mp4","userId":7,"username":"ruoruo","videoId":7}', 1, '2026-09-26 22:14:31', '2026-09-26 22:14:31');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (42, 3, 6, 5, '{"avatarUrl":"1","coverUrl":"","playUrl":"/videos/20260916/c5932115d2604d92840c295082c76856.mp4","userId":6,"username":"ruohe","videoId":6}', 1, '2026-09-26 22:53:11', '2026-09-26 22:53:11');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (43, 3, 6, 5, '{"avatarUrl":"1","coverUrl":"","playUrl":"/videos/20260916/c5932115d2604d92840c295082c76856.mp4","userId":6,"username":"ruohe","videoId":6}', 1, '2026-09-26 23:01:01', '2026-09-26 23:01:01');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (44, 3, 7, 1, '12312312', 1, '2026-10-02 10:13:19', '2026-10-02 10:13:20');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (45, 3, 6, 1, '123123', 1, '2026-10-02 10:13:28', '2026-10-02 10:13:28');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (46, 3, 6, 1, '2132114512412', 1, '2026-10-02 10:13:30', '2026-10-02 10:13:30');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (47, 3, 6, 1, 'dawdawd', 1, '2026-10-02 10:13:31', '2026-10-02 10:13:31');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (48, 3, 10, 1, '12', 1, '2026-10-11 01:20:59', '2026-10-11 01:20:59');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (49, 3, 7, 1, '123', 1, '2026-10-11 01:21:13', '2026-10-11 01:21:13');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (50, 3, 6, 5, '{"avatarUrl":"1","coverUrl":"","playUrl":"https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/81d577416591471a8d81ae7763fe4cea.mp4","userId":6,"username":"ruohe","videoId":8}', 1, '2026-10-12 19:53:02', '2026-10-12 19:53:02');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (51, 3, 6, 2, 'https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/9a0dea5a1ee44c59b3458aca03888e20.jpg', 1, '2026-10-12 19:56:38', '2026-10-12 19:56:39');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (52, 3, 8, 1, '看得到我的新头像吗', 1, '2026-10-15 20:40:02', '2026-10-15 20:40:03');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (53, 3, 6, 1, '看到了', 1, '2026-10-15 20:40:10', '2026-10-15 20:40:11');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (54, 3, 7, 1, '我的呢', 1, '2026-10-15 21:07:15', '2026-10-15 21:07:15');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (55, 3, 6, 1, '@群聊小助手 签到', 1, '2026-10-21 08:31:04', '2026-10-21 08:31:04');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (56, 3, 7, 1, '@群聊小助手 你好', 1, '2026-10-21 08:33:04', '2026-10-21 08:33:04');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (57, 3, 7, 1, '@群聊小助手 你好', 1, '2026-10-21 08:34:13', '2026-10-21 08:34:14');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (58, 3, 10, 1, '你好呀！很高兴见到你～有什么我可以帮你的吗？', 1, '2026-10-21 08:34:15', '2026-10-21 08:34:15');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (59, 3, 6, 1, '@群聊小助手 签到', 1, '2026-10-21 08:34:32', '2026-10-21 08:34:33');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (60, 3, 7, 1, '@群聊小助手 签到', 1, '2026-10-21 08:34:50', '2026-10-21 08:34:51');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (61, 3, 10, 1, '签到结果：true，连续签到天数：1', 1, '2026-10-21 08:34:50', '2026-10-21 08:34:51');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (62, 3, 7, 5, '{"avatarUrl":"https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/69a81a9c32424e85b5663ba6a55b4623.jpg","coverUrl":"https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/5e7205ac82c94712bc89cebdc1603bfe.jpg","playUrl":"https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/b02f5c2eef4d428d8f525e6b14a03930.mp4","userId":7,"username":"ruoruo","videoId":41}', 1, '2026-11-01 15:35:43', '2026-11-01 15:35:43');
INSERT INTO ruohevideo.group_message (id, group_id, sender_id, type, content, is_recalled, updated_time, created_time) VALUES (63, 3, 7, 1, '这个真好看吧', 1, '2026-11-01 15:35:48', '2026-11-01 15:35:48');
