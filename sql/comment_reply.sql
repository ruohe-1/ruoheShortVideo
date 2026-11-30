create table comment_reply
(
    id            bigint auto_increment comment '主键ID'
        primary key,
    comment_id    bigint                             not null comment '所属的根评论ID',
    user_id       bigint                             not null comment '回复用户ID',
    reply_user_id bigint                             not null comment '被回复的用户ID',
    content       text                               not null comment '回复内容',
    like_count    int      default 0                 null comment '评论获赞数',
    created_time  datetime default CURRENT_TIMESTAMP null comment '回复时间'
)
    comment '回复评论表';

create index idx_comment_id
    on comment_reply (comment_id)
    comment '展开评论时下的回复';

create index idx_reply_created
    on comment_reply (created_time);

INSERT INTO ruohevideo.comment_reply (id, comment_id, user_id, reply_user_id, content, like_count, created_time) VALUES (1, 3, 7, 6, '你好', 0, '2026-08-20 17:07:36');
INSERT INTO ruohevideo.comment_reply (id, comment_id, user_id, reply_user_id, content, like_count, created_time) VALUES (2, 4, 6, 7, '234', 0, '2026-09-03 19:26:55');
INSERT INTO ruohevideo.comment_reply (id, comment_id, user_id, reply_user_id, content, like_count, created_time) VALUES (3, 4, 6, 7, '234', 0, '2026-09-03 19:27:04');
INSERT INTO ruohevideo.comment_reply (id, comment_id, user_id, reply_user_id, content, like_count, created_time) VALUES (4, 5, 7, 6, '主播好厉害', 0, '2026-09-08 21:16:26');
INSERT INTO ruohevideo.comment_reply (id, comment_id, user_id, reply_user_id, content, like_count, created_time) VALUES (5, 16, 7, 6, 'hh谢谢', 0, '2026-10-25 18:29:23');
