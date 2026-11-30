create table user_view_history
(
    id             bigint auto_increment comment '主键ID'
        primary key,
    user_id        bigint                             not null comment '用户ID',
    video_id       bigint                             not null comment '视频ID',
    last_view_time datetime default CURRENT_TIMESTAMP null comment '最后一次播放时间',
    view_count     int      default 1                 null comment '观看次数',
    max_progress   int      default 0                 null comment '最大播放进度(S)',
    constraint uk_user_video
        unique (user_id, video_id)
)
    comment '用户观看历史';

create index idx_user_time
    on user_view_history (user_id asc, last_view_time desc);

INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (1, 6, 7, '2026-09-24 20:43:37', 1, 56);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (2, 7, 7, '2026-09-24 20:53:50', 1, 51);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (3, 7, 6, '2026-09-24 20:54:15', 1, 437);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (4, 6, 8, '2026-10-12 20:11:22', 2, 60);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (5, 6, 6, '2026-10-12 19:55:24', 1, 403);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (7, 7, 3, '2026-10-14 19:09:49', 1, 60);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (8, 11, 19, '2026-10-18 23:14:00', 4, 6);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (9, 11, 15, '2026-10-18 23:14:40', 2, 8);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (14, 6, 19, '2026-10-25 17:57:27', 2, 7);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (16, 11, 41, '2026-10-25 17:59:24', 1, 11);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (17, 7, 41, '2026-11-01 15:35:43', 2, 11);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (18, 6, 41, '2026-11-01 15:49:23', 2, 11);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (20, 7, 43, '2026-11-01 15:48:33', 1, 3);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (22, 6, 43, '2026-11-04 20:35:51', 2, 3);
INSERT INTO ruohevideo.user_view_history (id, user_id, video_id, last_view_time, view_count, max_progress) VALUES (23, 6, 45, '2026-11-04 20:36:01', 2, 3);
