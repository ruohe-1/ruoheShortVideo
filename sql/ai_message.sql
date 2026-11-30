create table ai_message
(
    id                bigint auto_increment comment '主键ID'
        primary key,
    conversation_id   bigint                                not null comment '所属会话ID',
    user_id           bigint                                not null comment '关联用户ID',
    role              varchar(12)                           not null comment '发送角色 user/assistant/tool',
    content           mediumtext                            null comment '消息内容',
    status            varchar(12) default 'DONE'            null comment '消息状态：STREAMING/DONE/FAILED/INTERRUPTED',
    model             varchar(40)                           null comment '模型名',
    prompt_tokens     int         default 0                 null comment '输入token数 计费',
    completion_tokens int         default 0                 null comment '输出token数 计费',
    ttft_ms           int                                   null comment '首字延迟 监控',
    finish_reason     varchar(16)                           null comment '结束原因',
    trace_id          varchar(16)                           null comment '链路追踪ID',
    client_msg_id     varchar(40)                           null comment '客户端消息ID 幂等',
    created_time      datetime    default CURRENT_TIMESTAMP null,
    constraint uk_client
        unique (user_id, client_msg_id)
)
    comment 'AI消息表';

create index idx_conv_time
    on ai_message (conversation_id, id)
    comment '消息渲染';

create index idx_status
    on ai_message (status, created_time);

INSERT INTO ruohevideo.ai_message (id, conversation_id, user_id, role, content, status, model, prompt_tokens, completion_tokens, ttft_ms, finish_reason, trace_id, client_msg_id, created_time) VALUES (1, 1, 6, 'user', '你好 我叫若河', 'DONE', null, 0, 0, null, null, null, null, '2026-11-06 17:58:54');
INSERT INTO ruohevideo.ai_message (id, conversation_id, user_id, role, content, status, model, prompt_tokens, completion_tokens, ttft_ms, finish_reason, trace_id, client_msg_id, created_time) VALUES (2, 1, 6, 'assistant', '你好若河！👋 很高兴认识你，名字和平台同名，看来是缘分。

我可以帮你：
1. **选题/标题**：给你出主意、起吸引人的标题
2. **拍摄剪辑**：节奏、镜头、封面这些经验之谈
3. **平台功能**：上传、审核、关注、私信怎么用

想聊点什么？或者你手头有正在做的视频吗？', 'DONE', 'qwen3.8-flash', 0, 0, null, 'stop', null, null, '2026-11-06 17:58:54');
INSERT INTO ruohevideo.ai_message (id, conversation_id, user_id, role, content, status, model, prompt_tokens, completion_tokens, ttft_ms, finish_reason, trace_id, client_msg_id, created_time) VALUES (3, 1, 6, 'user', '你知道我是谁吗', 'DONE', null, 0, 0, null, null, null, 'dbfa5a9a-efad-42d5-9098-c76237f5be82', '2026-11-07 20:55:38');
INSERT INTO ruohevideo.ai_message (id, conversation_id, user_id, role, content, status, model, prompt_tokens, completion_tokens, ttft_ms, finish_reason, trace_id, client_msg_id, created_time) VALUES (4, 1, 6, 'assistant', '你好若河！👋

说实话，我并不真的"认识"你。我这边看不到你的账号资料、粉丝数或发布记录，除非你在对话里告诉我。

我能帮你做的是：
- 短视频选题、标题、文案、标签建议
- 拍摄、剪辑、发布节奏方面的经验
- 解释平台功能（上传、审核、关注、私信等）

想聊点什么？比如你最近在做什么类型的内容，我可以给点具体建议。', 'DONE', 'qwen3.8-flash', 0, 0, null, 'stop', null, null, '2026-11-07 20:55:38');
