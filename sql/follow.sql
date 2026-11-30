create table follow
(
    id           bigint auto_increment comment '主键ID'
        primary key,
    follower_id  bigint                             not null comment '关注者ID(粉丝)',
    followee_id  bigint                             not null comment '被关注者ID(博主)',
    created_time datetime default CURRENT_TIMESTAMP null comment '关注时间',
    constraint uk_follower_followee
        unique (follower_id, followee_id)
)
    comment '关注表';

create index idx_followee_id
    on follow (followee_id)
    comment '查某人所有粉丝 一般不展示';

INSERT INTO ruohevideo.follow (id, follower_id, followee_id, created_time) VALUES (2, 7, 6, '2026-08-25 15:05:59');
INSERT INTO ruohevideo.follow (id, follower_id, followee_id, created_time) VALUES (4, 6, 8, '2026-09-13 15:39:16');
INSERT INTO ruohevideo.follow (id, follower_id, followee_id, created_time) VALUES (5, 7, 8, '2026-09-13 15:39:53');
INSERT INTO ruohevideo.follow (id, follower_id, followee_id, created_time) VALUES (6, 7, 10, '2026-09-19 23:49:42');
INSERT INTO ruohevideo.follow (id, follower_id, followee_id, created_time) VALUES (7, 10, 10, '2026-09-20 13:50:04');
INSERT INTO ruohevideo.follow (id, follower_id, followee_id, created_time) VALUES (8, 10, 6, '2026-09-20 13:50:08');
INSERT INTO ruohevideo.follow (id, follower_id, followee_id, created_time) VALUES (9, 10, 8, '2026-09-20 13:51:48');
INSERT INTO ruohevideo.follow (id, follower_id, followee_id, created_time) VALUES (10, 10, 7, '2026-09-20 13:51:53');
INSERT INTO ruohevideo.follow (id, follower_id, followee_id, created_time) VALUES (12, 6, 10, '2026-09-26 21:55:14');
INSERT INTO ruohevideo.follow (id, follower_id, followee_id, created_time) VALUES (15, 11, 8, '2026-10-18 19:18:41');
