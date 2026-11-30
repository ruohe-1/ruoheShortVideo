create table comment_root
(
    id           bigint auto_increment comment '主键ID'
        primary key,
    video_id     bigint                             not null comment '所属视频ID',
    user_id      bigint                             not null comment '评论用户ID',
    like_count   int      default 0                 null comment '评论获赞数',
    content      text                               not null comment '评论内容',
    created_time datetime default CURRENT_TIMESTAMP null comment '评论时间'
)
    comment '根评论表';

create index idx_comment_created
    on comment_root (created_time);

create index idx_video_id
    on comment_root (video_id)
    comment '按视频查评论';

INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (1, 1, 7, 0, '有人说话吗', '2026-08-20 16:58:40');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (2, 1, 7, 0, '没人', '2026-08-20 16:59:07');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (3, 1, 6, 0, '有人说话吗', '2026-08-20 17:00:12');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (4, 2, 7, 0, '主播好厉害', '2026-08-25 15:06:21');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (6, 2, 7, 0, '我说主播很厉害你知道吗', '2026-09-08 23:49:12');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (7, 3, 6, 0, 'NIhao1', '2026-09-13 16:14:53');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (8, 1, 10, 0, '666', '2026-09-20 13:53:07');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (10, 2, 8, 0, '123', '2026-10-11 01:23:47');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (11, 8, 6, 0, 'L厉不厉害', '2026-10-12 19:52:35');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (12, 6, 6, 0, '1', '2026-10-12 20:12:52');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (13, 18, 6, 0, '111', '2026-10-21 08:35:37');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (14, 19, 11, 0, '123', '2026-10-21 08:38:57');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (15, 18, 11, 0, '222', '2026-10-21 08:39:55');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (16, 40, 6, 0, '主播好美', '2026-10-25 17:57:03');
INSERT INTO ruohevideo.comment_root (id, video_id, user_id, like_count, content, created_time) VALUES (17, 41, 6, 0, '主播好帅', '2026-11-01 15:49:42');
