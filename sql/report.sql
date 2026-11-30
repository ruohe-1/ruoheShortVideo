create table report
(
    id              bigint auto_increment comment '主键ID'
        primary key,
    reporter_id     bigint                             not null comment '举报人ID',
    target_type     tinyint                            not null comment '举报对象类型 1-视频、2-评论、3-用户、4-私信',
    target_id       bigint                             not null comment '举报对象ID',
    reason_type     tinyint                            null comment '举报原因大类 1-色情低俗、2-违法信息、3-骚扰谩骂',
    reason_desc     varchar(255)                       null comment '举报原因补充描述',
    status          tinyint  default 0                 null comment '处理状态。0-待审核、1-已驳回、2-已处理、3-待补充证据',
    handler_user_id bigint                             null comment '处理人ID',
    handler_remark  varchar(255)                       null comment '处理备注 仅内部可见',
    handler_time    datetime                           null comment '处理时间',
    created_time    datetime default CURRENT_TIMESTAMP null comment '举报时间'
)
    comment '举报记录表';

create index idx_status_time
    on report (status, created_time);

INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (1, 7, 1, 7, 1, '我不喜欢：我不喜欢她', 0, null, null, null, '2026-10-09 22:35:38');
INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (2, 7, 2, 5, 1, '谩骂攻击', 2, 6, '我不喜欢这个评论', '2026-10-10 22:02:07', '2026-10-09 22:51:18');
INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (3, 8, 2, 6, 2, '色情低俗', 1, 6, '证据不足 无法分辨', '2026-10-10 22:09:07', '2026-10-10 22:08:30');
INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (4, 7, 2, 9, 1, '谩骂攻击', 2, 6, '辱骂了', '2026-10-10 22:12:11', '2026-10-10 22:11:31');
INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (5, 8, 4, 7, 3, '未成年相关', 2, 6, '禁言他1个小时', '2026-10-11 00:18:51', '2026-10-11 00:18:05');
INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (6, 7, 1, 7, 1, '我不喜欢：我不喜欢这个视频', 2, 6, '已下架', '2026-10-11 01:05:03', '2026-10-11 01:04:40');
INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (7, 8, 2, 6, 1, '谩骂攻击', 1, 6, '证据不足', '2026-10-11 01:23:04', '2026-10-11 01:21:51');
INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (8, 7, 2, 10, 1, '谩骂攻击', 0, null, null, null, '2026-10-11 01:24:04');
INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (9, 7, 4, 8, 3, '未成年相关：要求禁言', 2, 6, '违法', '2026-10-11 01:24:50', '2026-10-11 01:24:28');
INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (10, 8, 4, 7, 1, '内容违规', 2, 6, '你不能再发类似消息', '2026-10-11 01:27:28', '2026-10-11 01:27:08');
INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (11, 7, 1, 18, 2, '侵犯权益：盗视频的这个', 0, null, null, null, '2026-10-18 17:21:44');
INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (12, 8, 1, 20, 2, '侵犯权益：123', 0, null, null, null, '2026-10-21 08:41:04');
INSERT INTO ruohevideo.report (id, reporter_id, target_type, target_id, reason_type, reason_desc, status, handler_user_id, handler_remark, handler_time, created_time) VALUES (13, 8, 4, 7, 1, '内容违规：123', 2, 6, '123', '2026-10-21 08:42:24', '2026-10-21 08:42:10');
