create table user_high
(
    id             bigint auto_increment comment '主键ID'
        primary key,
    username       varchar(50)                                     not null comment '用户名:用于登录展示',
    nickname       varchar(64)                                     not null comment '用户昵称',
    password       varchar(255)                                    not null comment '密码(bcrypt)',
    avatar_url     varchar(500)                                    null comment '头像url',
    signature      varchar(500) default '该用户很懒,什么也没留下~' null comment '个人简介',
    follow_count   bigint       default 0                          null comment '关注数',
    follower_count bigint       default 0                          null comment '粉丝数',
    total_likes    bigint       default 0                          null comment '获赞总数',
    role           tinyint      default 0                          not null comment '角色：0普通用户 1创作者 2审核员 3管理员',
    status         tinyint      default 1                          not null comment '状态：1正常 2冻结 3封禁',
    created_time   datetime     default CURRENT_TIMESTAMP          not null comment '注册时间',
    updated_time   datetime     default CURRENT_TIMESTAMP          not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_bot         tinyint      default 0                          null comment '0-普通用户 1-AI机器人',
    mute_until     datetime                                        null comment '禁言截止时间',
    ban_until      datetime                                        null comment '封号截止时间',
    constraint uk_username
        unique (username),
    constraint username
        unique (username)
)
    comment '用户基础信息表(高频访问)';

create index idx_role
    on user_high (role)
    comment '管理员按角色筛选用户';

create index idx_status
    on user_high (status);

INSERT INTO ruohevideo.user_high (id, username, nickname, password, avatar_url, signature, follow_count, follower_count, total_likes, role, status, created_time, updated_time, is_bot, mute_until, ban_until) VALUES (6, 'ruohe', '若河', ' ', 'https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/469dc09458284c1585cee922ea353a1e.jpg', '明日之后1', 2, 2, 5, 3, 1, '2026-08-12 11:01:06', '2026-10-18 15:48:19', 0, null, null);
INSERT INTO ruohevideo.user_high (id, username, nickname, password, avatar_url, signature, follow_count, follower_count, total_likes, role, status, created_time, updated_time, is_bot, mute_until, ban_until) VALUES (7, 'ruoruo', '若若', ' ', 'https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/69a81a9c32424e85b5663ba6a55b4623.jpg', '该用户很懒,什么也没留下~', 3, 1, 1, 0, 1, '2026-08-20 15:19:58', '2026-10-21 08:42:24', 0, '2026-10-21 09:42:24', null);
INSERT INTO ruohevideo.user_high (id, username, nickname, password, avatar_url, signature, follow_count, follower_count, total_likes, role, status, created_time, updated_time, is_bot, mute_until, ban_until) VALUES (8, 'ruohe2', 'ruohe2', ' ', 'https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/3f471cb6c5b44b8abd39271230e3ba4a.jpg', '该用户很懒,什么也没留下~', 0, 4, 3, 0, 1, '2026-09-13 15:33:33', '2026-10-21 08:39:52', 0, '2026-10-11 02:24:50', null);
INSERT INTO ruohevideo.user_high (id, username, nickname, password, avatar_url, signature, follow_count, follower_count, total_likes, role, status, created_time, updated_time, is_bot, mute_until, ban_until) VALUES (10, 'ai_assistant', '群聊小助手', ' ', 'https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/28204dcfe3b64b428a9ff518a62e53ee.jpg', '该用户很懒,什么也没留下~', 4, 3, 1, 0, 1, '2026-09-18 15:30:21', '2026-10-18 16:02:20', 1, null, null);
INSERT INTO ruohevideo.user_high (id, username, nickname, password, avatar_url, signature, follow_count, follower_count, total_likes, role, status, created_time, updated_time, is_bot, mute_until, ban_until) VALUES (11, 'qinghe', '清和', ' ', 'https://ruohe-java.oss-cn-beijing.aliyuncs.com/2026/10/fa5af7a5eec245f8aa4753ad2b5cfc3d.jpg', '该用户很懒,什么也没留下~', 1, 0, 2, 0, 1, '2026-10-18 19:18:30', '2026-10-28 19:46:43', 0, null, null);
INSERT INTO ruohevideo.user_high (id, username, nickname, password, avatar_url, signature, follow_count, follower_count, total_likes, role, status, created_time, updated_time, is_bot, mute_until, ban_until) VALUES (12, 'ruoruoruo', 'ruoruoruo', ' ', null, '该用户很懒,什么也没留下~', 0, 0, 0, 0, 1, '2026-10-21 08:28:07', '2026-10-21 08:28:07', 0, null, null);
