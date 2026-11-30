create table `group`
(
    id                bigint auto_increment comment '群聊表主键ID'
        primary key,
    owner_id          bigint                             not null comment '群主ID',
    avatar_url        varchar(255)                       null comment '群聊头像',
    name              varchar(255)                       null comment '群聊昵称',
    signature         varchar(255)                       null comment '群聊简介',
    member_count      int      default 1                 null comment '群聊人数',
    last_message      varchar(500)                       null comment '最后一条消息内容',
    last_message_type tinyint  default 1                 null comment '最后一条消息类型：1-文本 2-图片 3-语音 4-视频',
    last_message_time datetime                           null comment '最后一条消息时间',
    status            tinyint  default 1                 not null comment '状态：1正常 2冻结 3封禁',
    updated_time      datetime default CURRENT_TIMESTAMP null on update CURRENT_TIMESTAMP comment '更新时间',
    created_time      datetime default CURRENT_TIMESTAMP null comment '创建时间'
);

INSERT INTO ruohevideo.`group` (id, owner_id, avatar_url, name, signature, member_count, last_message, last_message_type, last_message_time, status, updated_time, created_time) VALUES (3, 7, null, '演示群1', '演示', 3, '这个真好看吧', 1, '2026-11-01 15:35:48', 1, '2026-11-01 15:35:48', '2026-09-13 16:36:38');
