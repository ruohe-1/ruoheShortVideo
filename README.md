# ruoheShortVideo 后端

> 一个短视频平台的后端服务，基于 Spring Boot 3 构建，提供视频、社交、私信群聊、弹幕、图文、配乐、AI 审核、AI 助手、数据看板、举报审核等完整能力。

## 技术栈

![Java](https://img.shields.io/badge/Java-23-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.4-6DB33F?logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.13-FF6600?logo=rabbitmq&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-24-2496ED?logo=docker&logoColor=white)

- **Java 23** + **Spring Boot 3.4.1**，**MyBatis** 3.0.4（MySQL 8）
- **Redis**：验证码、签到、热搜、热度榜、弹幕限流、SSE 事件总线、分布式锁
- **RabbitMQ**：群消息、STOMP 广播、弹幕落库、AI 摘要/画像、播放量异步落库
- **WebSocket + STOMP**（私信 / 群聊实时推送，多实例广播）+ **SSE**（AI 任务流式推送）
- **JWT** 双 token 无感刷新 + **AOP** 禁言封禁校验
- **阿里云 OSS**（视频 / 聊天 / 头像上传）+ **ffmpeg**（转码、首帧封面）
- **Spring Security Crypto**（BCrypt）+ **ip2region**（IP 地区解析）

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

## 技术亮点

**① AI 回答的可恢复流式传输**
问题：SSE 流式回答依赖单实例连接，浏览器刷新或实例重启会让回答中断，用户只能重问。
方案：生成与连接解耦——回答事件写入 Redis Stream（`XADD` + 单调序号），HTTP 层只做回放与追增量；前端记录 `lastSeq`，断线后带 `?from=` 续传。
结果：回答中途杀进程或刷新页面，前端 3 秒内自动续上，不丢字。

**② RAG 混合检索**
问题：单一向量检索对关键词 / 专有名词不敏感，召回质量不稳。
方案：BM25 与向量（text-embedding-v4）双路召回，RRF 融合排序，rerank 模型（gte-rerank-v2）二次重排，二重阈值过滤低置信度片段。
结果：站内知识库问答命中率与准确率提升，配合语义缓存进一步降本。

**③ 三层记忆**
问题：多轮对话需要上下文，全量历史进 prompt 成本高，长期偏好随时间漂移。
方案：Redis 热窗口存最近对话、MySQL 存滚动摘要、长期画像按时间衰减，按需注入 prompt。
结果：多轮对话连贯，token 成本可控，个性化随使用逐步累积。

**④ AI 网关治理**
问题：大模型调用昂贵且易被滥用 / 击穿。
方案：Redis 分布式锁（SET NX EX 180s）+ 分钟令牌桶（10/分钟）+ 日额度 + 熔断器降级 + 语义缓存兜底重复问题；Redis 故障时放行不阻塞业务。
结果：单用户并发受限、token 日耗可控，AI 服务异常时快速熔断避免雪崩。

**⑤ 内容生产链**
问题：大视频上传体验差、图文 / 配乐需要新形态、人工审核成本高。
方案：OSS 分片上传 + 断点续传（5MB 一片、并发 3、失败重试），图文与配乐参数化（服务端零转码），AI 审核规则 → OCR → NSFW → 多模态精审。
结果：2GB 视频可断点续传，图文 / 配乐走一条链路，审核自动化。

## 快速开始

### 环境要求

- JDK 23、MySQL 8、Redis、RabbitMQ、ffmpeg（在 PATH 中）
- 可选：阿里云 OSS、Python AI 服务

### 配置

复制 `.env.example` 为 `.env` 并填写本地值（数据库、Redis、RabbitMQ、JWT 密钥、OSS、AI 服务地址等）。`application.yml` 通过 `${VAR:default}` 占位符读取，默认激活 `dev` profile；生产配置在 `application-prod.yml`，所有变量无默认值、缺失即启动报错。

### 运行

```bash
mvn spring-boot:run
```

服务默认端口 `8080`。

> 完整三端（前端 + 后端 + AI）Docker Compose 部署见主仓库 [`ruoheShortVideo-ALL`](https://github.com/ruohe-1/ruoheShortVideo-ALL) 的 `deploy/`。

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

## 性能

> 实测环境：阿里云 2 核 4G / 单实例 / 100Mbps / Docker Compose 五容器，本地 Windows → 公网 IP。压测与复现见主仓库 [`scripts/loadtest/`](https://github.com/ruohe-1/ruoheShortVideo-ALL/tree/main/scripts/loadtest)。

### 只读接口

| 场景 | 并发 | QPS | p50 | p95 | p99 | 备注 |
|---|---|---|---|---|---|---|
| 视频详情 | 256 | 2304 | 97ms | 199ms | 280ms | |
| 会话列表 | 256 | 2711 | 81ms | 150ms | 245ms | |
| 弹幕列表 | 256 | 2086 | 110ms | 215ms | 313ms | 按时间窗查 |
| 推荐流 | 256 | 789 | 162ms | 844ms | 2.05s | 热路径 println 已注释（未复测） |
| 搜索 | 64 | 1200 | 51ms | 81ms | 101ms | 去掉同步写热搜后（原 227） |
| 登录 | 8 | 24 | 324ms | 464ms | 581ms | bcrypt 故意慢 |

### AI 助手（SSE）

| 场景 | 首字延迟（TTFT） | 备注 |
|---|---|---|
| 单用户串行 | 2.56~4.45s（中位 3.3s） | 1 个工具，token 较收紧前降 37% |
| 7 账号并发 | 中位 4.2s / 最大 8.04s | 7/7 成功，瓶颈在模型侧配额 |
| 语义缓存命中 | 288~350ms | `route=cache`，0 token |

瓶颈与取舍：登录受 bcrypt 限制（故意慢）；AI 助手每用户单并发 + 10 次/分钟令牌桶，
同账号并发 >1 的 429 属于限流设计；读接口 2000~2700 QPS 为 2 核上的实测上限。

优化记录：

- 搜索去同步写热搜：216 → **1190 QPS**（5.5x），p99 508ms → 101ms
- AI 工具路由收敛：token 6500 → **4080**（-37%），TTFT 4~6s → 2.5~4.4s

## 关联仓库

- **主仓库**（前端 + 本后端 + AI 服务 + 部署 + 文档）：[ruoheShortVideo-ALL](https://github.com/ruohe-1/ruoheShortVideo-ALL)
- **AI 服务**（Python FastAPI）：[ruoheShortVideo-aiServices](https://github.com/ruohe-1/ruoheShortVideo-aiServices)
