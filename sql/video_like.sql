create table video_like
(
    id           bigint auto_increment comment '主键ID'
        primary key,
    user_id      bigint                             null comment '点赞用户ID',
    video_id     bigint                             null comment '被点赞视频ID',
    created_time datetime default CURRENT_TIMESTAMP null comment '点赞时间',
    constraint uk_user_video
        unique (user_id, video_id)
)
    comment '点赞信息表';

INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (3, 6, 1, '2026-08-20 16:57:06');
INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (5, 7, 1, '2026-08-20 17:22:38');
INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (7, 7, 2, '2026-08-25 15:38:15');
INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (9, 6, 2, '2026-09-08 21:30:32');
INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (10, 10, 7, '2026-09-20 13:50:07');
INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (11, 10, 6, '2026-09-20 13:50:09');
INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (12, 10, 4, '2026-09-20 13:50:10');
INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (14, 6, 8, '2026-10-12 19:52:43');
INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (15, 6, 18, '2026-10-15 20:40:32');
INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (16, 11, 19, '2026-10-21 08:38:54');
INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (17, 11, 18, '2026-10-21 08:39:52');
INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (18, 7, 41, '2026-10-25 18:28:57');
INSERT INTO ruohevideo.video_like (id, user_id, video_id, created_time) VALUES (19, 6, 41, '2026-10-28 19:46:43');
