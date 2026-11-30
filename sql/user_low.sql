create table user_low
(
    id            bigint auto_increment comment '主键ID'
        primary key,
    user_id       bigint                             not null comment '关联user_high的ID 逻辑外键',
    phone         varchar(20)                        null comment '手机号',
    email         varchar(100)                       null comment '邮箱',
    password_hash varchar(256)                       not null comment '密码哈希值',
    last_login_at datetime default CURRENT_TIMESTAMP not null comment '最后登录时间',
    last_login_ip varchar(64)                        not null comment '最后登录IP',
    created_time  datetime default CURRENT_TIMESTAMP not null comment '注册时间',
    updated_time  datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    constraint uk_email
        unique (email),
    constraint uk_phone
        unique (phone)
)
    comment '用户敏感信息表(低频访问)';

create index idx_user_id
    on user_low (user_id);

INSERT INTO ruohevideo.user_low (id, user_id, phone, email, password_hash, last_login_at, last_login_ip, created_time, updated_time) VALUES (6, 6, '14223132342', null, '$2a$10$EvmDYzWWztEKOHspDbxGmOtK.lE0jfgxVeCIL0f2r.LmmCXbC2FoW', '2026-08-12 11:01:06', '广东', '2026-08-12 11:01:06', '2026-10-18 15:48:19');
INSERT INTO ruohevideo.user_low (id, user_id, phone, email, password_hash, last_login_at, last_login_ip, created_time, updated_time) VALUES (7, 7, '15218234234', null, '$2a$10$dSlX65CKv3AZ6gfS59X.eOVldMcV3Kn0vlSmvgtanI0ajcMMsMtei', '2026-08-20 15:19:58', '广东', '2026-08-20 15:19:58', '2026-10-18 16:00:40');
INSERT INTO ruohevideo.user_low (id, user_id, phone, email, password_hash, last_login_at, last_login_ip, created_time, updated_time) VALUES (8, 8, '17820034231', null, '$2a$10$1nN0.ZBf1gmOrpFpn5YbJ.6CikB.EjEqYK96Nz0HehDEY1/aSf8vi', '2026-09-13 15:33:33', '广东', '2026-09-13 15:33:33', '2026-10-18 16:01:09');
INSERT INTO ruohevideo.user_low (id, user_id, phone, email, password_hash, last_login_at, last_login_ip, created_time, updated_time) VALUES (9, 10, '15218203423', null, '$2a$10$kp2joj5MmGfCsgErAbk6Ru8WzXa2nkK.nGxSiriLHn5QCZX94NDEq', '2026-09-18 15:30:21', '广东', '2026-09-18 15:30:21', '2026-10-18 16:01:53');
INSERT INTO ruohevideo.user_low (id, user_id, phone, email, password_hash, last_login_at, last_login_ip, created_time, updated_time) VALUES (10, 11, '17820035419', null, '$2a$10$ALWST32ogS1vU1GNaH0Xie6MEUJYfko/RsdoSZZaDT6GeoIwxMmli', '2026-10-18 19:18:30', '127.0.0.1', '2026-10-18 19:18:30', '2026-10-18 19:18:30');
INSERT INTO ruohevideo.user_low (id, user_id, phone, email, password_hash, last_login_at, last_login_ip, created_time, updated_time) VALUES (11, 12, '15218205999', null, '$2a$10$kBjB7/FcbmHnoxOqy8.b6u7rkEtkMAGy/SJhLLrDw2RaXX5aMaY1i', '2026-10-21 08:28:07', '127.0.0.1', '2026-10-21 08:28:07', '2026-10-21 08:28:07');
