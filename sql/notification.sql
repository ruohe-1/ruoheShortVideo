create table notification
(
    id           bigint auto_increment comment '主键ID'
        primary key,
    receiver_id  bigint                               not null comment '接收通知的用户ID',
    sender_id    bigint                               not null comment '触发通知的用户ID',
    type         tinyint                              not null comment '通知类型: 1点赞 2评论 3关注 4回复评论',
    target_type  tinyint                              not null comment '关联对象类型：1视频 2评论',
    target_id    bigint                               not null comment '关联对象ID',
    content      varchar(255)                         null comment '动态内容快照',
    is_read      tinyint(1) default 0                 null comment '是否已读 0未读 1已读',
    video_id     bigint                               null comment '冗余字段：关联的视频ID（用于展示视频卡片）',
    created_time datetime   default CURRENT_TIMESTAMP null,
    report_id    bigint                               null
);

create index idx_receiver_status
    on notification (receiver_id asc, is_read asc, created_time desc);

INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (1, 7, 6, 1, 2, 3, '点赞了你的评论', 1, 2, '2026-09-03 19:41:34', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (2, 6, 7, 4, 2, 4, '主播好厉害', 1, 2, '2026-09-08 21:16:26', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (3, 6, 7, 2, 2, 6, '我说主播很厉害你知道吗', 1, 2, '2026-09-08 23:49:12', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (4, 6, 7, 1, 2, 5, '点赞了你的评论', 1, 2, '2026-09-09 18:28:32', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (5, 8, 6, 3, 3, 6, '关注了你', 1, null, '2026-09-13 15:39:16', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (6, 8, 7, 3, 3, 7, '关注了你', 1, null, '2026-09-13 15:39:53', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (7, 8, 6, 2, 2, 7, 'NIhao1', 1, 3, '2026-09-13 16:14:53', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (8, 10, 7, 3, 3, 7, '关注了你', 1, null, '2026-09-19 23:49:42', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (9, 6, 10, 3, 3, 10, '关注了你', 1, null, '2026-09-20 13:50:09', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (10, 6, 10, 1, 1, 6, '赞了你的视频', 1, 6, '2026-09-20 13:50:09', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (11, 6, 10, 1, 1, 4, '赞了你的视频', 1, 4, '2026-09-20 13:50:11', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (12, 8, 10, 3, 3, 10, '关注了你', 1, null, '2026-09-20 13:51:49', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (13, 7, 10, 3, 3, 10, '关注了你', 1, null, '2026-09-20 13:51:54', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (14, 7, 10, 2, 2, 8, '666', 1, 1, '2026-09-20 13:53:07', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (15, 10, 6, 3, 3, 6, '关注了你', 1, null, '2026-09-26 21:55:11', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (16, 10, 6, 3, 3, 6, '关注了你', 1, null, '2026-09-26 21:55:15', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (17, 10, 6, 1, 1, 7, '赞了你的视频', 1, 7, '2026-10-09 13:40:30', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (18, 7, 6, 6, 2, 5, '您所举报的内容已受到处理，详情如下：我不喜欢这个评论', 1, null, '2026-10-10 22:02:07', 2);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (19, 8, 6, 6, 2, 6, '证据不足 无法分辨', 1, 2, '2026-10-10 22:09:07', 3);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (20, 6, 8, 2, 2, 9, '主播其实很一般', 1, 2, '2026-10-10 22:11:08', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (21, 8, 6, 6, 2, 9, '你发布的内容已被处理：辱骂了', 1, null, '2026-10-10 22:12:11', 4);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (22, 7, 6, 6, 2, 9, '您所举报的内容已受到处理，详情如下：辱骂了', 1, null, '2026-10-10 22:12:11', 4);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (23, 7, 6, 6, 4, 7, '禁言他1个小时', 1, null, '2026-10-11 00:18:51', 5);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (24, 8, 6, 6, 4, 7, '您所举报的用户已受到处理，详情如下：禁言他1个小时', 1, null, '2026-10-11 00:18:51', 5);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (25, 10, 6, 6, 1, 7, '你发布的内容已被处理：已下架', 1, 7, '2026-10-11 01:05:03', 6);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (26, 7, 6, 6, 1, 7, '您所举报的内容已受到处理，详情如下：已下架', 1, 7, '2026-10-11 01:05:03', 6);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (27, 8, 6, 6, 2, 6, '证据不足', 1, 2, '2026-10-11 01:23:04', 7);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (28, 6, 8, 2, 2, 10, '123', 1, 2, '2026-10-11 01:23:47', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (29, 8, 6, 6, 4, 8, '违法', 1, null, '2026-10-11 01:24:50', 9);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (30, 7, 6, 6, 4, 8, '您所举报的用户已受到处理，详情如下：违法', 1, null, '2026-10-11 01:24:50', 9);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (31, 7, 6, 6, 4, 7, '你不能再发类似消息', 1, null, '2026-10-11 01:27:28', 10);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (32, 8, 6, 6, 4, 7, '您所举报的用户已受到处理，详情如下：你不能再发类似消息', 1, null, '2026-10-11 01:27:28', 10);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (33, 8, 6, 1, 1, 18, '赞了你的视频', 1, 18, '2026-10-15 20:40:32', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (34, 8, 11, 3, 3, 11, '关注了你', 1, null, '2026-10-18 19:18:41', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (35, 8, 6, 2, 2, 13, '111', 1, 18, '2026-10-21 08:35:37', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (36, 8, 11, 1, 1, 19, '赞了你的视频', 1, 19, '2026-10-21 08:38:55', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (37, 8, 11, 2, 2, 14, '123', 1, 19, '2026-10-21 08:38:57', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (38, 8, 11, 1, 1, 18, '赞了你的视频', 1, 18, '2026-10-21 08:39:52', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (39, 8, 11, 2, 2, 15, '222', 1, 18, '2026-10-21 08:39:55', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (40, 7, 6, 6, 4, 7, '123', 1, null, '2026-10-21 08:42:24', 13);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (41, 8, 6, 6, 4, 7, '您所举报的用户已受到处理，详情如下：123', 0, null, '2026-10-21 08:42:24', 13);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (42, 7, 6, 2, 2, 16, '主播好美', 1, 40, '2026-10-25 17:57:03', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (43, 11, 7, 1, 1, 41, '赞了你的视频', 1, 41, '2026-10-25 18:28:57', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (44, 6, 7, 4, 2, 5, 'hh谢谢', 1, 40, '2026-10-25 18:29:23', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (45, 11, 6, 1, 1, 41, '赞了你的视频', 1, 41, '2026-10-28 19:46:44', null);
INSERT INTO ruohevideo.notification (id, receiver_id, sender_id, type, target_type, target_id, content, is_read, video_id, created_time, report_id) VALUES (46, 11, 6, 2, 2, 17, '主播好帅', 1, 41, '2026-11-01 15:49:42', null);
