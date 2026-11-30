create table message
(
    id              bigint auto_increment
        primary key,
    conversation_id bigint                             not null comment '所属会话ID',
    sender_id       bigint                             not null comment '发送者ID',
    receiver_id     bigint                             not null comment '接收者ID',
    type            tinyint  default 1                 not null comment '消息类型：1-文本 2-图片 3-语音 4-视频',
    content         text                               null comment '消息内容（文本或文件URL）',
    status          tinyint  default 0                 null comment '状态：0-发送中 1-已发送 2-已读 3-撤回',
    created_time    datetime default CURRENT_TIMESTAMP null
);

create index idx_conversation_time
    on message (conversation_id asc, created_time desc);

create index idx_sender_receiver
    on message (sender_id, receiver_id);

INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (1, 2, 7, 6, 1, '你好', 2, '2026-09-09 17:54:30');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (2, 2, 6, 7, 1, '你好 你叫什么名字', 2, '2026-09-09 17:57:39');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (3, 2, 7, 6, 1, '我叫 若若', 2, '2026-09-09 17:57:48');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (4, 2, 7, 6, 1, '你呢', 2, '2026-09-09 17:57:57');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (5, 2, 6, 7, 1, '我叫若河呀', 2, '2026-09-09 17:58:05');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (6, 2, 6, 7, 1, '你喜欢谁', 2, '2026-09-09 17:58:19');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (7, 2, 7, 6, 1, '我喜欢你', 2, '2026-09-09 17:58:31');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (8, 2, 7, 6, 1, '你呢', 2, '2026-09-09 17:58:35');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (9, 2, 7, 6, 1, '你喜欢我吗', 2, '2026-09-09 17:58:38');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (10, 2, 6, 7, 2, '/videos/20260909/6_b58c12c1-1f17-4e08-bb3c-04da444cb250.png', 2, '2026-09-09 17:58:50');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (11, 2, 7, 6, 1, '这是什么', 2, '2026-09-09 17:59:01');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (12, 2, 6, 7, 1, '这是小球', 2, '2026-09-09 17:59:24');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (13, 2, 7, 6, 1, '你呢', 2, '2026-09-09 17:59:30');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (14, 2, 6, 7, 1, '你谁', 2, '2026-09-09 18:11:19');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (17, 2, 6, 7, 2, '/videos/20260910/6_ab0f41a1-4d52-4d22-b501-6470459ef76a.png', 2, '2026-09-10 00:45:13');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (18, 2, 6, 7, 5, '{"avatarUrl":"1","coverUrl":"","playUrl":"/videos/20260916/c5932115d2604d92840c295082c76856.mp4","userId":6,"username":"ruohe","videoId":6}', 2, '2026-09-26 23:01:02');
INSERT INTO ruohevideo.message (id, conversation_id, sender_id, receiver_id, type, content, status, created_time) VALUES (19, 2, 6, 7, 5, '{"avatarUrl":"https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/469dc09458284c1585cee922ea353a1e.jpg","coverUrl":"https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/4deb5544b710432d9a0b094b34143eea.jpg","playUrl":"https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/c2370d85086b4c63a46c6877d38e4b67.mp4","userId":6,"username":"ruohe","videoId":18}', 2, '2026-10-21 08:35:22');
