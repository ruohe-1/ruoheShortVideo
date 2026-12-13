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

**① 双 token 无感刷新**
问题：单 token 过期即掉线，体验差；token 一旦泄露长期有效，风险高。
方案：accessToken 短时（默认 30 分钟）+ refreshToken 长效（默认 30 天）；refreshToken 的 jti 在 Redis 白名单登记，刷新时「一换一」——旧的立即作废，改密码 / 封号支持全量撤销。
结果：用户无感续期，token 泄露窗口收敛到分钟级，注销与封号即时生效。

**② 大文件分片上传 + 断点续传**
问题：大视频整块上传，网络抖动就前功尽弃。
方案：OSS multipart 分片，5MB 一片、并发 3、失败重试；服务端记录已传分片，刷新浏览器后按 `status` 续传。
结果：2GB 视频稳定上传，刷新不丢进度，同一链路支持图文与配乐发布。

**③ 弹幕系统与敏感词过滤**
问题：高并发弹幕直写数据库会打垮 DB；垃圾弹幕与敏感词需实时拦截。
方案：令牌桶限流 + `clientMsgId` md5 去重 + MQ 批量落库；屏蔽词 + 字典树（Trie）敏感词过滤。
结果：弹幕前端乐观上屏、后端异步落库，峰值不压库，敏感内容即时拦截。

**④ 多实例：SSE 事件总线 + STOMP 广播 + 分布式锁**
问题：SSE / WebSocket 强绑定单实例，多实例部署时进度与消息丢失。
方案：AI 任务事件写入 Redis Stream（`XADD` + 单调序号），HTTP 层按 `from` 回放续传；群聊经 RabbitMQ relay 跨实例广播；定时任务用分布式锁保证单实例执行。
结果：生成与连接解耦，多实例 / 刷新不丢进度，定时任务不重复跑。

**⑤ AI 网关治理**
问题：大模型调用昂贵且易被滥用 / 击穿。
方案：Redis 分布式锁 + 分钟令牌桶 + 日额度 + 熔断器降级 + 语义缓存兜底重复问题；Redis 故障时放行不阻塞业务。
结果：单用户并发受限、token 日耗可控，AI 服务异常时快速熔断避免雪崩。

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

## 关联仓库

- **主仓库**（前端 + 本后端 + AI 服务 + 部署 + 文档）：[ruoheShortVideo-ALL](https://github.com/ruohe-1/ruoheShortVideo-ALL)
- **AI 服务**（Python FastAPI）：[ruoheShortVideo-aiServices](https://github.com/ruohe-1/ruoheShortVideo-aiServices)
