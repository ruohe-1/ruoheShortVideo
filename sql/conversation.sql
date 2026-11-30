create table conversation
(
    id                 bigint auto_increment comment '主键ID'
        primary key,
    user1_id           bigint                             not null comment '用户1ID 小的一个 用于去重',
    user2_id           bigint                             not null comment '用户2ID 大的一个 用于去重',
    last_message       varchar(500)                       null comment '最后一条消息内容 冗余快照',
    last_message_time  datetime                           null comment '最后一条消息时间',
    last_message_type  tinyint  default 1                 null comment '最后一条消息类型：1-文本 2-图片 3-语音 4-视频',
    unread_count_user1 int      default 0                 null comment '用户1未读数',
    unread_count_user2 int      default 0                 null comment '用户2未读数',
    created_time       datetime default CURRENT_TIMESTAMP null,
    updated_time       datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP,
    constraint uk_users
        unique (user1_id, user2_id)
);

create index idx_user1_time
    on conversation (user1_id asc, updated_time desc);

create index idx_user2_time
    on conversation (user2_id asc, updated_time desc);

INSERT INTO ruohevideo.conversation (id, user1_id, user2_id, last_message, last_message_time, last_message_type, unread_count_user1, unread_count_user2, created_time, updated_time) VALUES (2, 6, 7, '分享[视频]', '2026-10-21 08:35:22', 5, 0, 0, '2026-09-09 17:54:29', '2026-10-21 08:35:32');
