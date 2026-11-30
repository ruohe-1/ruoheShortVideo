create table group_user
(
    id                   bigint auto_increment comment '群聊成员表主键ID'
        primary key,
    group_id             bigint                             not null comment '群聊ID',
    user_id              bigint                             not null comment '群成员ID(用户ID)',
    role                 tinyint  default 0                 null comment '0-普通成员 1-管理员 2-群主',
    unread_count         int      default 0                 null comment '该成员未读消息数',
    last_read_message_id bigint   default 0                 null comment '最后已读的消息ID',
    type                 tinyint  default 0                 null comment '进群方式：0直接进入 1拉取进入 2扫码进群',
    created_time         datetime default CURRENT_TIMESTAMP null comment '创建时间(入群时间)',
    constraint uk_group_user
        unique (group_id, user_id)
);

create index idx_user
    on group_user (user_id);

INSERT INTO ruohevideo.group_user (id, group_id, user_id, role, unread_count, last_read_message_id, type, created_time) VALUES (7, 3, 7, 2, 0, 63, 0, '2026-09-13 16:36:38');
INSERT INTO ruohevideo.group_user (id, group_id, user_id, role, unread_count, last_read_message_id, type, created_time) VALUES (8, 3, 6, 0, 0, 63, 1, '2026-09-13 16:36:38');
INSERT INTO ruohevideo.group_user (id, group_id, user_id, role, unread_count, last_read_message_id, type, created_time) VALUES (9, 3, 8, 0, 10, 53, 1, '2026-09-13 16:36:38');
INSERT INTO ruohevideo.group_user (id, group_id, user_id, role, unread_count, last_read_message_id, type, created_time) VALUES (10, 3, 10, 0, 39, null, 1, '2026-09-19 23:49:56');
