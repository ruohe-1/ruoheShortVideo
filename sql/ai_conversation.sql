create table ai_conversation
(
    id            bigint auto_increment comment '主键ID'
        primary key,
    user_id       bigint                                 not null comment '关联用户id',
    title         varchar(100) default '新对话'          null comment '会话标题',
    summary       text                                   null comment 'L2滚动摘要',
    msg_count     int          default 0                 null comment '消息条数',
    last_msg_time datetime                               null comment '最后一条消息时间',
    deleted       tinyint      default 0                 null comment '软删除 0未删1已删',
    created_time  datetime     default CURRENT_TIMESTAMP null comment '会话创建时间'
)
    comment 'AI会话表';

create index idx_user_time
    on ai_conversation (user_id, last_msg_time)
    comment '查询消息索引';

INSERT INTO ruohevideo.ai_conversation (id, user_id, title, summary, msg_count, last_msg_time, deleted, created_time) VALUES (1, 6, '演示对话1', null, 4, '2026-11-07 20:55:40', 0, '2026-11-06 17:58:54');
