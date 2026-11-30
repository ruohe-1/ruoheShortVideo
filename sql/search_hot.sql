create table search_hot
(
    id           bigint auto_increment comment '主键ID'
        primary key,
    keyword      varchar(64)                        not null comment '热搜词',
    search_count bigint   default 0                 null comment '搜索频率',
    stat_date    date                               not null comment '统计日期',
    created_time datetime default CURRENT_TIMESTAMP null comment '创建时间',
    constraint uk_keyword_date
        unique (keyword, stat_date)
)
    comment '热搜词日统计表';

create index idx_date_count
    on search_hot (stat_date asc, search_count desc);

INSERT INTO ruohevideo.search_hot (id, keyword, search_count, stat_date, created_time) VALUES (1, '深圳天文台脚下的海边🏖️', 1, '2026-10-18', '2026-10-18 17:26:35');
INSERT INTO ruohevideo.search_hot (id, keyword, search_count, stat_date, created_time) VALUES (2, '明日之后', 6, '2026-10-18', '2026-10-18 17:27:40');
INSERT INTO ruohevideo.search_hot (id, keyword, search_count, stat_date, created_time) VALUES (7, '深圳', 1, '2026-10-18', '2026-10-18 17:47:34');
INSERT INTO ruohevideo.search_hot (id, keyword, search_count, stat_date, created_time) VALUES (9, 'ruohe2', 8, '2026-10-21', '2026-10-21 08:38:42');
INSERT INTO ruohevideo.search_hot (id, keyword, search_count, stat_date, created_time) VALUES (17, 'ruoruo', 3, '2026-10-21', '2026-10-21 08:39:13');
INSERT INTO ruohevideo.search_hot (id, keyword, search_count, stat_date, created_time) VALUES (20, '灰色运动内衣', 1, '2026-11-01', '2026-11-01 19:42:52');
INSERT INTO ruohevideo.search_hot (id, keyword, search_count, stat_date, created_time) VALUES (21, '摩托车日常', 1, '2026-11-01', '2026-11-01 19:43:04');
