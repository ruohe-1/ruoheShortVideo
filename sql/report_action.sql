create table report_action
(
    id           bigint auto_increment comment '主键ID'
        primary key,
    report_id    bigint                             not null comment '关联举报ID',
    target_type  tinyint                            not null comment '冗余，方便查询 1视频 2评论 3用户 4私信 5群聊 6群消息',
    target_id    bigint                             not null comment '目标业务ID',
    action_type  tinyint                            not null comment '1删除 2下架 3警告 4禁言 5封号 6驳回',
    duration     int                                null comment '禁言/封号时间(小时) null表示永久',
    reason       varchar(255)                       null comment '理由',
    handler_id   bigint                             null comment '处理人',
    expire_time  datetime                           null comment '处置到期时间',
    created_time datetime default CURRENT_TIMESTAMP null comment '创建时间'
)
    comment '举报处理记录表';

INSERT INTO ruohevideo.report_action (id, report_id, target_type, target_id, action_type, duration, reason, handler_id, expire_time, created_time) VALUES (1, 2, 2, 5, 2, null, '我不喜欢这个评论', 6, null, '2026-10-10 22:02:07');
INSERT INTO ruohevideo.report_action (id, report_id, target_type, target_id, action_type, duration, reason, handler_id, expire_time, created_time) VALUES (2, 3, 2, 6, 7, null, '证据不足 无法分辨', 6, null, '2026-10-10 22:09:07');
INSERT INTO ruohevideo.report_action (id, report_id, target_type, target_id, action_type, duration, reason, handler_id, expire_time, created_time) VALUES (3, 4, 2, 9, 1, null, '辱骂了', 6, null, '2026-10-10 22:12:11');
INSERT INTO ruohevideo.report_action (id, report_id, target_type, target_id, action_type, duration, reason, handler_id, expire_time, created_time) VALUES (4, 5, 4, 7, 4, 1, '禁言他1个小时', 6, '2026-10-11 01:18:51', '2026-10-11 00:18:51');
INSERT INTO ruohevideo.report_action (id, report_id, target_type, target_id, action_type, duration, reason, handler_id, expire_time, created_time) VALUES (5, 6, 1, 7, 2, null, '已下架', 6, null, '2026-10-11 01:05:03');
INSERT INTO ruohevideo.report_action (id, report_id, target_type, target_id, action_type, duration, reason, handler_id, expire_time, created_time) VALUES (6, 7, 2, 6, 7, null, '证据不足', 6, null, '2026-10-11 01:23:04');
INSERT INTO ruohevideo.report_action (id, report_id, target_type, target_id, action_type, duration, reason, handler_id, expire_time, created_time) VALUES (7, 9, 4, 8, 4, 1, '违法', 6, '2026-10-11 02:24:50', '2026-10-11 01:24:50');
INSERT INTO ruohevideo.report_action (id, report_id, target_type, target_id, action_type, duration, reason, handler_id, expire_time, created_time) VALUES (8, 10, 4, 7, 3, null, '你不能再发类似消息', 6, null, '2026-10-11 01:27:28');
INSERT INTO ruohevideo.report_action (id, report_id, target_type, target_id, action_type, duration, reason, handler_id, expire_time, created_time) VALUES (9, 13, 4, 7, 4, 1, '123', 6, '2026-10-21 09:42:24', '2026-10-21 08:42:24');
