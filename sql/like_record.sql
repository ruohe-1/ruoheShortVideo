create table like_record
(
    id           bigint auto_increment
        primary key,
    user_id      bigint                             not null comment '点赞用户ID',
    target_type  tinyint                            not null comment '目标类型：1-评论，2-回复',
    target_id    bigint                             not null comment '目标ID（评论ID 或 回复ID）',
    created_time datetime default CURRENT_TIMESTAMP null,
    constraint uk_user_target
        unique (user_id, target_type, target_id)
);

create index idx_target
    on like_record (target_type, target_id);

INSERT INTO ruohevideo.like_record (id, user_id, target_type, target_id, created_time) VALUES (6, 7, 1, 5, '2026-09-09 18:28:32');
