# simple-chat

> Android 即时通讯技术验证项目：自建 IM 服务端，验证登录、消息、好友、群聊与 10 万在线架构。

## 📋 目录

- [项目简介](#项目简介)
- [技术栈](#技术栈)
- [项目结构](#项目结构)
- [环境要求](#环境要求)
- [快速开始](#快速开始)
- [配置说明](#配置说明)
- [部署指南](#部署指南)
- [API 文档](#api-文档)
- [常见问题](#常见问题)

## 项目简介

`simple-chat` 是一个技术验证项目，目标是用自建服务端验证即时通讯场景的产品级需求，并按 10 万并发在线设计可扩容架构。当前完成 M1–M4：账号认证、个人资料、MinIO 媒体上传/下载、好友与群聊、会话与消息、未读与增量同步、Netty WebSocket 网关 + Redis Streams 跨节点实时投递，以及 Android 客户端的登录、会话列表与文本聊天（M4 基础版）。

完整设计、容量模型、Redis Streams 投递与扩容方案见 [docs/design.md](docs/design.md)。

### 核心功能

- [x] 用户名 + 密码注册、登录、登出、JWT 鉴权
- [x] 当前用户、个人资料修改、头像绑定
- [x] 图片/语音上传到 MinIO，登录态下载
- [x] 业务写接口幂等（`Idempotency-Key` + `Content-Digest`）
- [x] 统一响应体、全局异常、雪花 ID 字符串输出、Knife4j 文档
- [x] 用户搜索、好友申请、同意/拒绝、好友列表
- [x] 创建群聊、群详情与成员列表
- [x] 单聊/群聊会话、消息发送、历史分页、增量同步、未读与已读位点
- [x] 消息 seq 分配与 `clientMsgId` 幂等
- [x] WebSocket 网关（Netty，8081）+ 握手 JWT 鉴权 + JSON 文本帧
- [x] Redis Streams 投递：每实例独立 consumer group、`XACK`、`XAUTOCLAIM` 接管、`MAXLEN` 裁剪
- [x] 本地会话订阅表、在线状态（多端）、`conversation.changed` / `friend.request` 控制事件
- [x] Nginx 多实例：HTTP 七层 / WS 四层 `least_conn`
- [x] Android 骨架：登录/注册、会话列表、单聊/群聊文本消息、WS 实时收发与重连（M4）
- [ ] 图片/语音/图文混合/Emoji/本地通知（M5）
- [ ] 群聊 UI、个人设置、压测与扩容演练（M6）

## 技术栈

| 分类 | 技术 | 版本 |
| --- | --- | --- |
| 运行环境 | JDK | 17.0.21.1 |
| 构建 | Maven | 3.9.8 |
| 后端框架 | Spring Boot | 3.5.16 |
| 安全 | Spring Security + jjwt | 6.5.x / 0.13.0 |
| ORM | MyBatis-Plus | 3.5.19 |
| 数据库 | MySQL | 8.0.37 |
| 缓存/幂等 | Redis + Redisson | 6.2.6 / 3.52.0 |
| 对象存储 | MinIO | minio/minio:latest |
| API 文档 | Knife4j | 5.9.2 |
| 工具 | Lombok + Hutool | 随 Boot / 5.8.48 |
| 客户端 | Kotlin + Jetpack Compose | 2.2.10 / BOM 2025.09.00 |
| 客户端构建 | AGP / Gradle | 9.5.0 / 9.6.1 |

## 项目结构

```text
simple-chat/
├── simple-chat-parent/          # Maven 聚合根（仓库根不放 pom.xml）
│   ├── pom.xml                  # 父 POM：版本管理、编译参数、测试开关
│   ├── simple-chat-common/      # 响应体、错误码、业务异常、对象转换工具
│   ├── simple-chat-framework/   # 安全、JWT、幂等、MyBatis-Plus、MinIO、全局异常
│   └── simple-chat-server/      # 启动类与 auth/user/friend/group/chat/media 业务模块
│       └── src/main/resources/  # application.yml、logback-spring.xml
├── db/
│   ├── schema.sql               # 9 张表建表脚本（手工执行）
│   └── seed.sql                 # alice/bobby 测试账号
├── deploy/
│   ├── nginx.conf               # 生产 3 实例：8080 HTTP L7 + 8081 TCP stream L4
│   └── nginx.local.conf         # 本机两实例验证配置（18080/18081、18082/18083）
├── docs/
│   ├── design.md                # 系统设计、容量模型、扩容方案
│   ├── prompt.md                # 原始需求
│   ├── design/                  # Figma 导出截图（21 张 PNG）
│   └── screenshots/m4/          # Android 客户端实机截图（M4）
├── simple-chat-android/         # Kotlin + Compose 客户端
│   ├── app/src/main/java/com/simplechat/app/
│   │   ├── data/                # Retrofit、DataStore、WS 客户端、仓库
│   │   ├── feature/             # auth / chats / contacts / profile
│   │   ├── navigation/          # AppRoot、登录与主界面导航
│   │   └── ui/                  # theme 与通用组件
│   └── app/src/main/res/        # 设计稿裁切头像、主题、网络安全配置
├── logs/                        # 运行日志（启动后生成）
└── README.md
```

## 环境要求

- JDK 17+，Maven 3.9+
- Android 构建：Gradle 9.6+、Android SDK Platform 36（本机 `D:/Android/Sdk`）、JDK 17
- Docker（本机已有 `mysql-8.0`、`redis-6.2.6`、`minio` 容器）
- MySQL 8.0、Redis 6.2.6、MinIO
- 端口：8080（HTTP）、8081（WebSocket）、3306（MySQL）、6379（Redis）、9000/9001（MinIO）

## 快速开始

### 1. 准备中间件

本机若已有以下容器可跳过；没有时用对应命令启动：

```bash
docker run -d --name mysql-8.0 -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=123456 mysql:8.0

docker run -d --name redis-6.2.6 -p 6379:6379 redis:6.2.6

docker run -d --name minio -p 9000:9000 -p 9001:9001 \
  -e MINIO_ROOT_USER=admin -e MINIO_ROOT_PASSWORD=12345678 \
  minio/minio:latest server /data --console-address ":9001"
```

### 2. 导入数据库

```bash
docker exec -i mysql-8.0 mysql -uroot -p123456 < db/schema.sql
docker exec -i mysql-8.0 mysql -uroot -p123456 < db/seed.sql
```

脚本均为手工执行，应用启动不会自动改库。`seed.sql` 创建两个测试账号：

| 用户名 | 密码 | 昵称 |
| --- | --- | --- |
| `alice` | `123456` | Alice |
| `bobby` | `123456` | Bobby |

### 3. 启动后端

```bash
cd simple-chat-parent
mvn -q -DskipTests package
cd ..
java -Dfile.encoding=UTF-8 -jar simple-chat-parent/simple-chat-server/target/simple-chat-server-1.0.0.jar
```

启动后：

```bash
curl -s http://127.0.0.1:8080/actuator/health
```

预期返回 `{"status":"UP"}`。

### 4. 运行测试

```bash
cd simple-chat-parent
mvn test -Dmaven.test.skip=false
```

父 POM 默认设置 `maven.test.skip=true` 以加快打包；执行测试时必须显式覆盖。

### 5. 冒烟调用

```bash
# 注册
curl -s -X POST http://127.0.0.1:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"carol","password":"123456","nickname":"Carol"}'

# 登录后取 token
TOKEN=$(curl -s -X POST http://127.0.0.1:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"123456"}' \
  | python -c "import sys,json;print(json.load(sys.stdin)['data']['accessToken'])")

# 当前用户
curl -s http://127.0.0.1:8080/api/auth/me \
  -H "Authorization: Bearer $TOKEN"
```

修改资料、上传媒体属于幂等写接口，必须带 `Idempotency-Key` 与 `Content-Digest`。示例：

```bash
BODY='{"nickname":"AliceNew"}'
DIGEST=$(python -c "import hashlib,base64,sys;print('sha-256=:'+base64.b64encode(hashlib.sha256(sys.argv[1].encode()).digest()).decode()+':')" "$BODY")

curl -s -X PUT http://127.0.0.1:8080/api/users/me \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: profile-20261210-01" \
  -H "Content-Digest: $DIGEST" \
  --data-binary "$BODY"
```

## 配置说明

配置文件：`simple-chat-parent/simple-chat-server/src/main/resources/application.yml`。

| 配置项 | 说明 | 默认值 |
| --- | --- | --- |
| `server.port` | 后端 HTTP 端口 | `8080` |
| `spring.datasource.username` | MySQL 用户名 | `root` |
| `spring.datasource.password` | MySQL 密码 | `123456` |
| `spring.data.redis.host` | Redis 地址 | `127.0.0.1` |
| `spring.data.redis.port` | Redis 端口 | `6379` |
| `simple-chat.jwt.secret` | JWT 密钥，至少 32 字节 | 开发密钥（生产必须替换） |
| `simple-chat.jwt.expire-hours` | 令牌有效期（小时） | `168` |
| `simple-chat.ws.port` | Netty WebSocket 端口 | `8081` |
| `simple-chat.ws.path` | WS 握手路径 | `/ws` |
| `simple-chat.ws.instance-id` | 实例标识，用于 consumer group 与 presence | `node-{server.port}` |
| `simple-chat.ws.stream-key` | 投递 Stream key | `im:dispatch` |
| `simple-chat.ws.stream-maxlen` | Stream 近似裁剪长度 | `200000` |
| `simple-chat.ws.idle-timeout-seconds` | 读空闲断开秒数 | `75` |
| `simple-chat.ws.presence-ttl-seconds` | `im:online:{userId}` 过期秒数 | `90` |
| `simple-chat.ws.claim-idle-seconds` | XAUTOCLAIM 最小空闲秒数 | `60` |
| `simple-chat.minio.endpoint` | MinIO 地址 | `http://127.0.0.1:9000` |
| `simple-chat.minio.access-key` | MinIO Access Key | `admin` |
| `simple-chat.minio.secret-key` | MinIO Secret Key | `12345678` |
| `simple-chat.minio.bucket` | 媒体桶，启动时自动创建 | `simple-chat` |
| `idempotent.in-progress-ttl` | 幂等处理中 TTL | `30s` |
| `idempotent.completed-ttl` | 幂等结果保留时间 | `24h` |

支持用环境变量覆盖：`MYSQL_USERNAME`、`MYSQL_PASSWORD`、`REDIS_HOST`、`REDIS_PORT`、`JWT_SECRET`、`MINIO_ENDPOINT`、`MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY`、`WS_PORT`、`INSTANCE_ID`、`WS_STREAM_KEY`。

## 部署指南

```bash
# 1. 打包（默认跳过测试）
cd simple-chat-parent
mvn clean package

# 2. 启动
cd ..
java -Dfile.encoding=UTF-8 -jar simple-chat-parent/simple-chat-server/target/simple-chat-server-1.0.0.jar
```

- 数据库脚本位于 `db/`，由人工执行，不引入 Flyway/Liquibase。
- 日志写入 `logs/simple-chat.log`，按天 + 100MB 滚动，保留 30 天。
- 多实例部署：每个实例用唯一 `INSTANCE_ID`（默认 `node-{server.port}`），Nginx 用 `deploy/nginx.conf` 做 8080 七层与 8081 四层转发；WS 长连接不需要 sticky session。
- 生产环境必须替换 `JWT_SECRET`、MinIO 密钥与数据库密码，并启用 HTTPS/WSS。

## API 文档

- Knife4j：`http://127.0.0.1:8080/doc.html`
- OpenAPI JSON：`http://127.0.0.1:8080/v3/api-docs`
- 健康检查：`http://127.0.0.1:8080/actuator/health`

M1–M2 已提供：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/register` | 注册 |
| POST | `/api/auth/login` | 登录 |
| POST | `/api/auth/logout` | 登出 |
| GET | `/api/auth/me` | 当前用户 |
| GET | `/api/users/search?keyword=` | 搜索用户 |
| GET | `/api/users/{id}` | 用户资料 |
| PUT | `/api/users/me` | 修改我的资料（幂等） |
| POST | `/api/media` | 上传图片/语音（幂等） |
| GET | `/api/media/{id}` | 读取媒体文件 |
| GET | `/api/friends` | 好友列表 |
| GET | `/api/friends/requests?type=` | 收到/发出的好友申请 |
| POST | `/api/friends/requests` | 发送好友申请（幂等） |
| POST | `/api/friends/requests/{id}/accept` | 同意好友申请（幂等） |
| POST | `/api/friends/requests/{id}/reject` | 拒绝好友申请（幂等） |
| POST | `/api/groups` | 创建群聊（幂等） |
| GET | `/api/groups/{id}` | 群详情 |
| GET | `/api/conversations` | 会话列表（含未读与最后一条消息） |
| GET | `/api/conversations/single?peerUserId=` | 获取/创建单聊会话 |
| GET | `/api/conversations/{id}/messages?beforeSeq=&afterSeq=&limit=` | 历史消息 / 增量同步 |
| POST | `/api/conversations/{id}/read` | 上报已读（幂等） |
| POST | `/api/messages` | 发送消息（幂等） |

## WebSocket 协议

- 地址：`ws://127.0.0.1:8081/ws`（生产用 `wss://`），握手头 `Authorization: Bearer <token>`；缺失或无效令牌直接返回 401。
- 帧格式：JSON 文本 `{type, data}`，不混用二进制帧。
- 服务端下发：

| type | data | 说明 |
| --- | --- | --- |
| `ready` | `{userId, serverTime}` | 连接就绪，客户端开始同步 |
| `message.new` | `{conversationId, message}` | 新消息，`message` 结构同 REST |
| `conversation.changed` | `{conversationId, action}` | 新增/移除会话订阅，`action` 为 `created`/`removed` |
| `friend.request` | `{request}` | 收到新的好友申请 |
| `pong` | `{serverTime}` | 心跳响应 |
| `error` | `{code, message}` | 帧格式或类型错误，连接保持 |

- 客户端仅发送 `{"type":"ping"}`，`pong` 同时刷新在线状态 TTL。
- 心跳与重连：客户端 OkHttp `pingInterval(25s)`；服务端 75s 读空闲断开；客户端按 1s→30s 指数退避 + 抖动重连，`ready` 后先拉会话列表，再按各会话 `afterSeq` 补拉。
- 推送是 at-least-once：同一 `messageId` 可能重复到达，客户端按 `messageId`/`seq` 去重。发送端在本机的连接也会收到自己的消息回显（HTTP 响应与 WS 推送二选一展示即可）。

## Android 客户端（M4）

`simple-chat-android/` 是 Kotlin + Jetpack Compose 客户端，已跑通登录/注册、会话列表、文本聊天与 WS 实时收发。

### 构建与安装

```bash
cd simple-chat-android
gradle :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

- 先启动后端（8080/8081）。客户端地址来自 `simple-chat-android/gradle.properties` 的 `serverHost`（当前 `192.168.0.150`），模拟器与手机共用；换网络后改这一项并重新构建即可。
- 手机测试需与开发机同一 Wi-Fi，且 Windows 防火墙放行 Java/8080/8081；debug 包已放开局域网明文，release 仍保持严格配置。
- 测试账号 `alice` / `bobby` / `carol`，密码 `123456`。
- 实机截图见 `docs/screenshots/m4/`。

### 已实现

- 登录/注册、DataStore 保存 token、自动登录
- 会话列表：未读数、最后一条消息、相对时间；WS 事件到达后自动刷新
- 单聊/群聊文本消息：历史分页、乐观发送、失败标记、已读上报；群聊两侧头像、发送者昵称与 “You” 标识
- WS：25s ping、1s→30s 指数退避重连、`ready` / `message.new` / `conversation.changed` / `pong`
- 联系人（好友列表、字母分组）与设置（六条目 + 退出登录）
- 已按 Figma 节点完成一轮 P0/P1 视觉对齐（颜色、字号、列表行、聊天、联系人、设置）

### 当前限制

- 头像由 `docs/design/` 的 PNG 裁切而来，仅作本地演示占位，正式包必须替换为用户上传头像。
- 图标用 Material Icons 近似，字体为系统 Roboto，与设计稿存在差异。
- 尚未接 Room 离线缓存、图片/语音消息与通知跳转（M5/M6）。

## 多实例与扩容验证

本机用 2~3 个实例 + Nginx 验证跨节点投递、节点故障与加节点，Nginx 配置见 `deploy/nginx.local.conf`（容器经 `host.docker.internal` 回连宿主机）。

```bash
# 1. 启动两个实例（HTTP/WS 端口成对，instance-id 必须唯一）
java -Dfile.encoding=UTF-8 -jar simple-chat-parent/simple-chat-server/target/simple-chat-server-1.0.0.jar \
  --server.port=18080 --simple-chat.ws.port=18081 --simple-chat.ws.instance-id=node-1
java -Dfile.encoding=UTF-8 -jar simple-chat-parent/simple-chat-server/target/simple-chat-server-1.0.0.jar \
  --server.port=18082 --simple-chat.ws.port=18083 --simple-chat.ws.instance-id=node-2

# 2. 启动 Nginx（占用 8080/8081）
docker run -d --name sc-nginx -p 8080:8080 -p 8081:8081 \
  -v "$PWD/deploy/nginx.local.conf:/etc/nginx/nginx.conf:ro" nginx:1.27.0

# 3. 观察在线状态与消费组
docker exec redis-6.2.6 redis-cli SMEMBERS "im:online:<userId>"
docker exec redis-6.2.6 redis-cli XINFO GROUPS im:dispatch
```

> Windows 下若 Docker 挂载路径转换异常，把 `-v` 写成绝对路径：`-v d:/MyProducts/simple-chat/deploy/nginx.local.conf:/etc/nginx/nginx.conf:ro`。

验收口径：

- 两个客户端落到不同节点（presence 同时出现 `node-1:*` 与 `node-2:*`），经 Nginx 统一端口互发消息实时可达。
- 杀掉一个节点：该节点连接断开，客户端重连落到另一节点，`GET /api/conversations/{id}/messages?afterSeq=` 补齐期间消息。
- 再加一个实例并加入 upstream：新连接按 `least_conn` 分布到新节点，Redis 中多出 `gw-node-3` 消费组，`XPENDING` 保持 0。
- 节点重启后由 `XAUTOCLAIM` 接管本组 PEL 中的挂起事件。各实例 consumer group 独立（广播语义），其他节点的组读不到该组 PEL，节点永久下线时以客户端补拉兜底。

## 常见问题

**Q: 启动报 8080 端口占用？**

A: 修改 `server.port`，或先确认是否有旧进程占用 8080。

**Q: 启动报 MySQL 连接失败？**

A: 确认容器已启动、端口 3306 未被本机 MySQL 服务占用；若改端口，同步修改 `spring.datasource.url`。

**Q: 上传返回 500 且日志提示 MinIO 初始化失败？**

A: 检查 `simple-chat.minio.endpoint` 与 access/secret key，确认 MinIO 的 9000 端口可访问；桶 `simple-chat` 会在启动时自动创建。

**Q: 调用 `PUT /api/users/me` 或 `POST /api/media` 返回 400？**

A: 这两个接口是幂等写接口，必须带 `Idempotency-Key`（8~128 位 `[A-Za-z0-9_-]`）与 `Content-Digest`（`sha-256=:<base64>:`）。同一操作重试必须复用同一个 key 与摘要。

**Q: 返回 409？**

A: 同一 `Idempotency-Key` 正在处理中，稍后用同一 key 重试；若首次结果超过 64KB 未缓存，也会返回 409。

**Q: 登出后原 token 还能用吗？**

A: 不能。登出会把 token 的 `jti` 写入 Redis 黑名单，直到 token 自然过期。

**Q: WS 握手返回 401？**

A: 握手必须带 `Authorization: Bearer <token>`，且 token 未被登出拉黑；HTTP 请求头与 WS 握手头是两套，别只给 REST 带。

**Q: 多实例下消息只在本节点收到？**

A: 检查各实例 `simple-chat.ws.instance-id` 是否唯一、`stream-key` 是否一致；每个实例应在 Redis 中有独立消费组 `gw-{instanceId}`（`XINFO GROUPS im:dispatch`），`XPENDING` 长期堆积说明消费线程异常。

**Q: 8081 端口被占用？**

A: 改 `simple-chat.ws.port` 或 `WS_PORT`；同一台机器上多实例必须使用不同 WS 端口，否则第二个实例启动失败。
