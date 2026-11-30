create table category
(
    id           bigint auto_increment comment '主键ID'
        primary key,
    parent_id    bigint   default 0                 null comment '父级分类ID 顶级0',
    level        tinyint                            null comment '层级深度',
    name         varchar(64)                        null comment '分类名称',
    status       tinyint  default 1                 null comment '状态 1-启用 / 0-禁用',
    created_time datetime default CURRENT_TIMESTAMP null comment '创建时间'
)
    comment '视频分类表';

INSERT INTO ruohevideo.category (id, parent_id, level, name, status, created_time) VALUES (1, 0, 1, '音乐', 1, '2026-10-14 19:35:53');
INSERT INTO ruohevideo.category (id, parent_id, level, name, status, created_time) VALUES (2, 0, 1, '舞蹈', 1, '2026-10-14 19:35:53');
INSERT INTO ruohevideo.category (id, parent_id, level, name, status, created_time) VALUES (3, 0, 1, '美食', 1, '2026-10-14 19:35:53');
INSERT INTO ruohevideo.category (id, parent_id, level, name, status, created_time) VALUES (4, 0, 1, '游戏', 1, '2026-10-14 19:35:53');
INSERT INTO ruohevideo.category (id, parent_id, level, name, status, created_time) VALUES (5, 0, 1, '知识', 1, '2026-10-14 19:35:53');
INSERT INTO ruohevideo.category (id, parent_id, level, name, status, created_time) VALUES (6, 0, 1, '生活', 1, '2026-10-14 19:35:53');
INSERT INTO ruohevideo.category (id, parent_id, level, name, status, created_time) VALUES (7, 0, 1, '影视', 1, '2026-10-14 19:35:53');
INSERT INTO ruohevideo.category (id, parent_id, level, name, status, created_time) VALUES (8, 0, 1, '体育', 1, '2026-10-14 19:35:53');
INSERT INTO ruohevideo.category (id, parent_id, level, name, status, created_time) VALUES (9, 0, 1, '科技', 1, '2026-10-14 19:35:53');
INSERT INTO ruohevideo.category (id, parent_id, level, name, status, created_time) VALUES (10, 0, 1, '搞笑', 1, '2026-10-14 19:35:53');
INSERT INTO ruohevideo.category (id, parent_id, level, name, status, created_time) VALUES (11, 0, 1, '时尚', 1, '2026-10-14 19:35:53');
INSERT INTO ruohevideo.category (id, parent_id, level, name, status, created_time) VALUES (12, 0, 1, '其他', 1, '2026-10-14 19:35:53');
