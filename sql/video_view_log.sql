create table video_view_log
(
    id              bigint auto_increment comment '主键ID'
        primary key,
    video_id        bigint                             not null comment '视频ID',
    user_id         bigint                             null comment '用户ID,未登录时为null',
    device_id       varchar(64)                        null comment '设备指纹',
    play_session_id varchar(64)                        not null comment '播放会话ID',
    play_duration   int                                not null comment '播放时长（秒）',
    total_duration  int                                null comment '总播放时长',
    ip              varchar(64)                        null comment 'IP地址',
    created_time    datetime default CURRENT_TIMESTAMP null,
    constraint uk_session
        unique (play_session_id) comment '唯一索引 防止同一会话重复插入'
)
    comment '播放明细记录';

create index idx_user_time
    on video_view_log (user_id asc, created_time desc)
    comment '查询某用户的观看历史';

create index idx_video_time
    on video_view_log (video_id asc, created_time desc)
    comment '查询某视频的播放明细';

INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (1, 7, 6, 'eafa274d-d038-45e6-820d-1b8b65847b23', '11cb3ec5-6d5c-4d2f-b28c-72c0fc806274', 56, 65, 'Reserved|Reserved|Reserved|0|0', '2026-09-24 20:43:37');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (2, 7, 7, 'eafa274d-d038-45e6-820d-1b8b65847b23', '48583a19-078c-45dd-9fe4-4ff0a8cf8965', 51, 65, 'Reserved|Reserved|Reserved|0|0', '2026-09-24 20:53:50');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (3, 6, 7, 'eafa274d-d038-45e6-820d-1b8b65847b23', '21d989bc-9933-4b2c-ad81-f8c218d14fbf', 437, 745, 'Reserved|Reserved|Reserved|0|0', '2026-09-24 20:54:15');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (4, 8, 6, 'eafa274d-d038-45e6-820d-1b8b65847b23', '869b2260-f250-4c1f-b36b-1ec63ca35a03', 60, 120, 'Reserved|Reserved|Reserved|0|0', '2026-10-12 19:53:04');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (5, 6, 6, 'eafa274d-d038-45e6-820d-1b8b65847b23', '9ad8e11b-2dcf-4be3-a4df-360602ec4c58', 403, 745, 'Reserved|Reserved|Reserved|0|0', '2026-10-12 19:55:24');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (6, 8, 6, 'eafa274d-d038-45e6-820d-1b8b65847b23', '957691a5-228d-4aa0-bebd-80f3d040f6a9', 60, 120, 'Reserved|Reserved|Reserved|0|0', '2026-10-12 20:11:19');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (7, 3, 7, '00ab8cb6-1052-48cd-803e-ac44d3eaf277', '6285bc56-86bf-483c-b1b9-52a20d3fbffe', 60, 120, 'Reserved|Reserved|Reserved|0|0', '2026-10-14 19:09:49');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (8, 19, 11, '00ab8cb6-1052-48cd-803e-ac44d3eaf277', '785db985-189e-45d7-be02-f7d5922c564b', 6, 7, 'Reserved|Reserved|Reserved|0|0', '2026-10-18 19:35:41');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (9, 15, 11, '00ab8cb6-1052-48cd-803e-ac44d3eaf277', 'fd6a5a40-f5e1-4be2-b9cd-769d45e519c2', 8, 15, 'Reserved|Reserved|Reserved|0|0', '2026-10-18 19:46:51');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (10, 19, 11, '00ab8cb6-1052-48cd-803e-ac44d3eaf277', '4f3caa9f-d707-4c8b-abdc-41e19b0fefd6', 4, 7, 'Reserved|Reserved|Reserved|0|0', '2026-10-18 19:47:09');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (11, 19, 11, '00ab8cb6-1052-48cd-803e-ac44d3eaf277', '0b654729-c695-4cb1-a986-4da58490c6e4', 4, 7, 'Reserved|Reserved|Reserved|0|0', '2026-10-18 19:47:59');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (12, 19, 11, '7497ef72-7d76-4c3e-ab7c-2476d9be9673', '88bf94f9-6225-4fc3-b5bc-100eb80ec67d', 4, 7, '0:0:0:0:0:0:0:1', '2026-10-18 23:13:56');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (13, 15, 11, '7497ef72-7d76-4c3e-ab7c-2476d9be9673', '92d9a314-3d1d-4107-92d9-0aa6ca951537', 8, 15, '0:0:0:0:0:0:0:1', '2026-10-18 23:14:40');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (14, 19, 6, 'c3ef3393-dab5-45c3-a5b7-14910712fe9c', '76a42476-1713-4025-8631-3cf201270dff', 4, 7, '0:0:0:0:0:0:0:1', '2026-10-25 17:56:33');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (15, 19, 6, 'c3ef3393-dab5-45c3-a5b7-14910712fe9c', '06988066-04a4-4415-b71f-2551961d8771', 7, 7, '0:0:0:0:0:0:0:1', '2026-10-25 17:57:24');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (16, 41, 11, '7497ef72-7d76-4c3e-ab7c-2476d9be9673', '4ab8458c-4222-4330-926a-616b66b06d5c', 11, 21, '0:0:0:0:0:0:0:1', '2026-10-25 17:59:24');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (17, 41, 7, '7497ef72-7d76-4c3e-ab7c-2476d9be9673', '09b6f8ca-1ceb-4643-aed8-5ea38a434060', 11, 21, '0:0:0:0:0:0:0:1', '2026-10-25 18:28:41');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (18, 41, 6, '7497ef72-7d76-4c3e-ab7c-2476d9be9673', '6c911509-febe-43b6-b746-58729dcdb45d', 11, 21, '0:0:0:0:0:0:0:1', '2026-10-28 19:46:40');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (19, 41, 7, '00ab8cb6-1052-48cd-803e-ac44d3eaf277', '52864cc0-f85a-498f-be75-52653301ac70', 11, 21, 'Reserved|Reserved|Reserved|0|0', '2026-11-01 15:35:43');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (20, 43, 7, '00ab8cb6-1052-48cd-803e-ac44d3eaf277', 'e5feb27c-b6c3-4cfe-b29e-fff4a4d58139', 3, 5, 'Reserved|Reserved|Reserved|0|0', '2026-11-01 15:48:33');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (21, 41, 6, 'eafa274d-d038-45e6-820d-1b8b65847b23', 'c34d327a-fd39-4754-87ba-297a4eb9c693', 11, 21, 'Reserved|Reserved|Reserved|0|0', '2026-11-01 15:49:22');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (22, 43, 6, '7497ef72-7d76-4c3e-ab7c-2476d9be9673', '65cf8855-bb15-4469-8e0d-bbd1d142f57a', 3, 5, '0:0:0:0:0:0:0:1', '2026-11-01 19:23:36');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (23, 45, 6, '7497ef72-7d76-4c3e-ab7c-2476d9be9673', '07c776a8-e529-4b0b-b3f2-7f10181fca97', 3, 6, '0:0:0:0:0:0:0:1', '2026-11-01 19:23:42');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (24, 43, 6, 'c3ef3393-dab5-45c3-a5b7-14910712fe9c', 'cf5c5107-12fa-45a2-86f7-c77d1e9a7033', 3, 5, '0:0:0:0:0:0:0:1', '2026-11-04 20:35:50');
INSERT INTO ruohevideo.video_view_log (id, video_id, user_id, device_id, play_session_id, play_duration, total_duration, ip, created_time) VALUES (25, 45, 6, 'c3ef3393-dab5-45c3-a5b7-14910712fe9c', '85f24163-ad5a-42cb-b011-27c37885f854', 3, 6, '0:0:0:0:0:0:0:1', '2026-11-04 20:35:59');
