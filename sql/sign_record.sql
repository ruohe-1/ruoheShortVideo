create table sign_record
(
    id           bigint auto_increment comment '主键ID'
        primary key,
    user_id      bigint                             not null comment '用户id',
    sign_date    date                               not null comment '签到日期',
    created_time datetime default CURRENT_TIMESTAMP null,
    constraint uk_user_date
        unique (user_id, sign_date) comment '防止定时任务重复执行导致重复插入'
);

create index idx_user_date
    on sign_record (user_id asc, sign_date desc);

