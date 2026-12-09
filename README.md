# ruoheShortVideo 后端

一个短视频平台的后端服务，基于 Spring Boot 3 构建，提供视频、社交、私信群聊、AI 审核、数据看板、举报审核等完整能力。

## 技术栈

- **Java 23** + **Spring Boot 3.4.1**
- **MyBatis** 3.0.4（MySQL 8）
- **Redis**（验证码、签到、热搜、热度榜、弹幕限流、SSE 事件总线、分布式锁）
- **RabbitMQ**（群消息、STOMP 广播、弹幕落库、AI 摘要/画像、播放量异步落库）
- **WebSocket + STOMP**（私信 / 群聊实时推送，多实例广播）
- **SSE**（AI 辅助任务流式推送，Redis Stream 事件总线支持多集群）
- **JWT**（无状态鉴权，双 token 无感刷新）+ **AOP**（禁言封禁校验）
- **阿里云 OSS**（视频 / 聊天 / 头像上传）
- **ffmpeg**（视频转码、首帧封面）
- **Spring Security Crypto**（BCrypt 密码加密）
- **ip2region**（IP 地区解析）
- **AI 审核 / AI 群聊机器人**（RestClient 调用 Python 侧）

## 功能模块

| 模块 | 说明 |
|------|------|
| 用户 `UserController` | 注册登录、个人信息、签到、头像上传、双 token 无感刷新 |
| 视频 `VideoController` | 分片上传、图文发布、转码、详情、推荐算法、搜索分类、播放量上报、配乐 |
| 社交 `SocialController` | 点赞、关注、评论、回复 |
| 会话 `ConversationController` | 私信、群聊、视频分享、群成员邀请 |
| 通知 `NotificationController` | 通知列表、已读 |
| 举报 `ReportController` | 提交举报、举报列表、处理、待补充证据 |
| 审核 `InternalController` | 视频审核、AI 审核结果 |
| AI 助手 `AssistantController` | 多轮对话、知识库 RAG、用户画像记忆、会话摘要 |
| AI 辅助创作 `SSEController` | AI 生成标题描述、任务进度 SSE 推送、失败重试 |
| 弹幕 `DanmakuController` | 弹幕收发、屏蔽词管理、敏感词过滤 |
| 配乐 `BgmController` | 配乐上传、列表、上下架 |
| 管理 `AdminController` | 用户列表、封禁 / 解封 |
| 我的 `MyController` | 我的视频、喜欢、关注、粉丝、观看历史 |
| 数据看板 `DashboardController` | 创作者统计、管理者 KPI |
| 搜索 `SearchController` | 联想、搜索历史、热搜榜 |
| WebSocket `WebSocketMessageController` | 私信 / 群聊消息收发 |

## 快速开始

### 环境要求

- JDK 23
- MySQL 8
- Redis
- RabbitMQ
- ffmpeg（转码用，需在 PATH 中）
- 可选：阿里云 OSS、Python AI 服务

### 配置

配置已环境变量化：复制 `.env.example` 为 `.env` 并填写本地值（数据库、Redis、RabbitMQ、JWT 密钥、OSS、AI 服务地址等）。`application.yml` 通过 `${VAR:default}` 占位符读取，默认激活 `dev` profile；生产配置在 `application-prod.yml`，所有变量无默认值、缺失即启动报错。

### 运行

```bash
mvn spring-boot:run
```

服务默认端口 `8080`。

## 项目结构

```
src/main/java/com/shortvideo/
├── annotation/       # 自定义注解（@PunishCheck 禁言封禁校验）
├── aspect/           # AOP 切面
├── client/           # 外部服务客户端（AI 审核 / AI 标题生成）
├── config/           # 配置类（WebSocket、RabbitMQ、线程池、SPA 路由）
├── consumer/         # MQ 消费者
├── controller/       # 控制器
├── enums/            # 枚举
├── exceptionHandler/ # 全局异常处理
├── governance/       # 配额治理、熔断、限流、分布式锁
├── interceptor/      # JWT 拦截器
├── listener/         # WebSocket 事件监听
├── mapper/           # MyBatis Mapper 接口
├── mq/               # MQ 生产者
├── pojo/             # dto / entity / vo
├── services/         # 服务接口与实现
├── sse/              # SSE 事件总线（直连 / Redis Stream）
├── strategy/         # 策略模式（举报处理）
├── task/             # 定时任务（热度榜、签到归档、热搜、画像衰减）
└── util/             # 工具类（含敏感词过滤）
src/main/resources/
├── mapper/             # MyBatis XML
├── static/             # 前端 SPA 构建产物
├── sensitive-words.txt # 敏感词表
├── application.yml     # 主配置（环境变量占位符）
└── ip2region_v4.xdb    # IP 地区库
sql/                    # 数据库建表脚本
```
