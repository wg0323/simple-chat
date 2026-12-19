# simple-chat

> 面向 Android 开发者的即时通讯技术验证项目：自建 IM 服务端，跑通登录、消息、好友、群聊，并按 10 万在线设计扩容方案。

## 📋 目录

- [项目简介](#项目简介)
- [界面预览](#界面预览)
- [技术栈](#技术栈)
- [项目结构](#项目结构)
- [环境要求](#环境要求)
- [快速开始](#快速开始)
- [配置说明](#配置说明)
- [部署指南](#部署指南)
- [常见问题](#常见问题)

## 项目简介

`simple-chat` 同时提供 Spring Boot 服务端和 Kotlin + Compose 客户端。M1–M5 已完成账号认证、媒体上传、好友与群聊、会话与消息、未读与增量同步、Netty WebSocket + Redis Streams 跨节点投递，以及 Android 端图片/语音/图文混合/Emoji/本地通知。Android 端接入登录、会话列表、联系人、单聊/群聊文本与富媒体消息、实时收发和断线重连。

M6 之前已插入并落地**朋友圈（Moments）**模块：好友可见动态流、我的朋友圈入口与发布（1~9 张图片或 15 秒内 MP4 视频）、点赞与平铺评论、Media3 全屏视频播放，设计见 [docs/moments-design.md](docs/moments-design.md)。

容量模型、Redis Streams 投递与扩容方案见 [docs/design.md](docs/design.md)。

一对一视频通话（开发阶段）已接入自托管 LiveKit：基于 LiveKit SFU 承载 1v1 音视频，Spring Boot 负责呼叫状态机、好友校验与 LiveKit 令牌签发，Android 端提供视频入口、来电页与通话页；设计与实施说明见 [docs/video-call-design.md](docs/video-call-design.md)。

### 核心功能

- √ 用户名 + 密码注册、登录、登出（auth-starter：30 分钟 access + refresh 轮换、会话撤销、登录限流、审计）
- √ 个人资料修改、头像文件绑定、用户搜索
- √ 图片/语音上传到 MinIO，登录态下载
- √ 业务写接口幂等（`Idempotency-Key` + `Content-Digest`）
- √ 统一响应体、全局异常、雪花 ID 字符串输出、Knife4j 文档
- √ 好友申请、同意/拒绝、好友列表
- √ 好友二维码后端：HMAC 签名令牌（默认 7 天有效）、`im_user.friend_qr_version` 重置后旧码立即失效；`GET /api/friends/qr-code`、`GET /api/friends/qr?token=`、`POST /api/friends/qr-code/reset`
- √ Android 好友添加：通讯录加号进入「添加朋友」（搜索用户、扫一扫、我的二维码）、用户资料页（按关系显示添加/等待验证/通过验证/已是好友）、「新的朋友」（收到的/发出的申请、接受/拒绝）；CameraX + ML Kit bundled 实时扫码，ZXing 本地生成二维码
- √ 创建群聊、群详情与成员列表
- √ 单聊/群聊会话、消息发送、历史分页、增量同步、未读与已读位点
- √ 消息 seq 分配与 `clientMsgId` 幂等
- √ WebSocket 网关（Netty，8081）+ 握手校验 access token 的端标识、认证版本与会话状态 + JSON 文本帧
- √ Redis Streams 投递：每实例独立 consumer group、`XACK`、`XAUTOCLAIM` 接管、`MAXLEN` 裁剪
- √ 本地会话订阅表、在线状态（多端）、`conversation.changed` / `friend.request` 控制事件
- √ Nginx 多实例：HTTP 七层 / WS 四层 `least_conn`
- √ Android 客户端：中文界面、登录/注册、自动登录、静默刷新、会话列表、联系人、设置、单聊/群聊文本消息、WS 实时收发与重连
- √ Android 图片消息：相册/拍照、1~9 张、最长边 1600px JPEG 80%、网格气泡、全屏预览
- √ Android 语音消息：按住录音/上滑取消、AAC 16kHz 单声道、语音气泡播放与时长
- √ 输入栏参考微信：左侧语音/键盘切换、中间输入框或“按住 说话”、右侧 Emoji 与加号；加号面板只保留相册和拍照
- √ Android 图文混合与 Unicode Emoji 面板（按光标位置插入）
- √ Android 本地通知：Android 13+ 运行时权限、非当前会话提醒、点击进入会话
- Android 端通知的后台送达受系统网络/进程策略限制，生产需接厂商推送（见常见问题）
- √ 朋友圈后端（moment 业务域）：发布（文字 0~1500 字、1~9 图或 1 视频）、好友 Feed/我的朋友圈游标分页、删除、点赞/取消点赞、平铺评论/删除评论；可见性服务端校验、计数原子增减、发布/点赞/评论幂等
- √ 媒体：支持 `video/mp4`（JCodec 校验 ≤15 秒、≤50MB）、图片宽高落库、`/api/media/{id}` Range 分段读取（206）；Servlet multipart 60MB/64MB、Nginx `client_max_body_size 64m`
- √ Android 朋友圈：底部第 4 个 Tab、设置页「我的朋友圈」入口、图文/视频发布（上传进度与失败重试、已传文件不重传）、点赞乐观更新、共享 Emoji 评论弹层、图片/视频全屏预览与 Media3 播放
- √ 一对一视频通话（LiveKit 自托管）：单聊会话发起、来电邀请、接听/拒接/取消/挂断/30 秒超时、忙线与好友校验、Redis 用户锁、短时效 LiveKit JWT、Android 端 LiveKit 音视频画面与前后摄像头/麦克风控制（仅好友单聊；开发阶段仅支持 App 在线来电）
- 群聊创建与群信息页、个人资料编辑（Android 端，规划中，M6）
- 压测与扩容演练（规划中，M6）

## 界面预览

以下截图覆盖首页会话列表、通讯录、朋友圈、设置、单聊和群聊。

### Android 客户端

| 首页 | 通讯录 | 朋友圈 |
| ---- | ---- | ---- |
| <img src="assets/app-home.png" width="240" alt="首页：会话列表、会话未读与最后一条消息、底部四个 Tab" /> | <img src="assets/app-contacts.png" width="240" alt="通讯录：我的联系人与好友列表" /> | <img src="assets/app-moments.png" width="240" alt="朋友圈：好友动态流、图文与视频卡片、点赞评论入口" /> |

| 设置 | 单聊 | 群聊 |
| ---- | ---- | ---- |
| <img src="assets/app-settings.png" width="240" alt="设置：个人资料、我的朋友圈入口、设置项与退出登录" /> | <img src="assets/app-chat.png" width="240" alt="单聊：在线状态、文字/Emoji/语音/图片气泡与输入栏" /> | <img src="assets/app-chat-group.png" width="240" alt="群聊：群名、发送者昵称与头像、多人文字/语音/图片消息" /> |

## 技术栈

| 分类 | 技术 | 版本 |
| --- | --- | --- |
| 运行环境 | JDK | 17.0.21 |
| 构建 | Maven | 3.9.8 |
| 后端框架 | Spring Boot | 3.5.16 |
| 认证 | auth-starter（Spring Security + jjwt） | 1.1.1 / 6.5.11 / 0.13.0 |
| ORM | MyBatis-Plus | 3.5.19 |
| 数据库 | MySQL | 8.0.37 |
| 缓存/幂等 | Redis + Redisson | 6.2.6 / 3.52.0 |
| 对象存储 | MinIO（服务端 / Java SDK） | RELEASE.2025-02-07T23-21-09Z / 8.5.17 |
| 接口文档 | Knife4j | 5.9.2 |
| 工具 | Lombok + Hutool | 1.18.46 / 5.8.48 |
| 客户端 | Kotlin + Jetpack Compose | 2.2.10 / BOM 2025.09.00 |
| 客户端图片 | Coil（Compose） | 2.7.0 |
| 客户端构建 | AGP / Gradle | 9.5.0 / 9.6.0 |
| 客户端 SDK | minSdk / compileSdk | 26 / 36 |
| 实时音视频 | LiveKit Server（自托管 SFU） | v1.14.1 |
| 客户端音视频 | LiveKit Android SDK | 2.32.0 |

## 项目结构

```text
simple-chat/
├── simple-chat-parent/          # Maven 聚合根（仓库根不放 pom.xml）
│   ├── pom.xml                  # 父 POM：版本管理、编译参数、测试开关
│   ├── simple-chat-common/      # 响应体、错误码、业务异常、对象转换工具
│   ├── simple-chat-framework/   # 安全兜底链、幂等、MyBatis-Plus、MinIO、全局异常
│   └── simple-chat-server/      # 启动类与 auth/user/friend/group/chat/media/moment 业务模块
│       └── src/main/resources/  # application.yml、logback-spring.xml
├── simple-chat-android/         # Kotlin + Compose 客户端
│   ├── app/src/main/java/com/simplechat/app/
│   │   ├── data/                # Retrofit、DataStore、WS 客户端、仓库、媒体压缩/上传/播放、Call 协调器
│   │   ├── feature/             # auth / chats / contacts / profile / moments / call
│   │   ├── navigation/          # AppRoot、登录与主界面导航、通知深链参数
│   │   ├── notification/        # 本地通知与通知渠道
│   │   └── ui/                  # theme 与通用组件
│   └── app/src/main/res/        # 头像、字符串、主题、网络安全配置、FileProvider 路径
├── assets/                      # README 界面预览截图
├── docker-compose.yml           # 项目专属中间件编排（MySQL/Redis/MinIO/LiveKit 一键启动）
├── db/
│   ├── schema.sql               # 9 张表建表脚本（手工执行）
│   ├── auth.sql                 # auth-starter 三张认证表（手工执行）
│   ├── video-call.sql           # 一对一视频通话 im_call 建表脚本（手工执行）
│   └── seed.sql                 # alice/bobby 测试账号
├── deploy/
│   ├── livekit/dev.yaml         # LiveKit 开发阶段单节点配置（node_ip / keys）
│   ├── nginx.conf               # 生产 3 实例：8080 HTTP L7 + 8081 TCP stream L4
│   └── nginx.local.conf         # 本机两实例验证配置（18080/18081、18082/18083）
├── docs/
│   ├── design.md                # 系统设计、容量模型、扩容方案
│   ├── video-call-design.md     # 一对一视频通话（LiveKit 自托管）设计
│   ├── prompt.md                # 原始需求
│   ├── design/                  # Figma 导出截图（21 张 PNG）
│   └── screenshots/m4/          # Android 客户端实机截图（M4）
├── logs/                        # 运行日志（启动后生成）
└── README.md
```

## 环境要求

- JDK 17+（本机 17.0.21），Maven 3.9+（本机 3.9.8）
- auth-starter 1.1.1 已安装到本地 Maven 仓库；首次执行 `cd D:/MyProducts/auth-starter && mvn install`
- Docker Desktop；中间件由项目根 `docker-compose.yml` 一键启动：`simple-chat-mysql`、`simple-chat-redis`、`simple-chat-minio`、`simple-chat-livekit`（独立容器名、端口与数据目录，不占用旧共享容器）
- Android SDK Platform 36（本机 `D:/Android/Sdk`），`adb` 位于 `D:/Android/Sdk/platform-tools/`
- Android 13+ 首次进入主页会请求通知权限；首次按住麦克风会请求录音权限；拍照走系统相机，不需要额外权限；视频通话按需申请相机与麦克风权限
- Python 3.11（快速开始里解析登录 token），curl
- 端口 8080（HTTP）、8081（WebSocket）、33306（MySQL）、36379（Redis）、39000/39001（MinIO）、7880/7881（LiveKit 信令/ICE TCP）、50000-50100/udp（LiveKit 媒体）

## 快速开始

### 后端启动

```bash
# 1. 启动项目专属中间件（MySQL / Redis / MinIO / LiveKit；独立端口与容器，不占用旧共享容器）
docker compose up -d

# 2. 查看状态：simple-chat-mysql、simple-chat-redis、simple-chat-livekit 为 healthy，simple-chat-minio 为 running
docker compose ps

# 3. 首次启动自动初始化 simple_chat 库（数据目录为空时执行 db/schema.sql、db/auth.sql、db/seed.sql、db/moments.sql、db/friend-qr.sql；
#    旧共享 mysql-8.0 正在运行且已有 simple_chat 时优先迁移；已有数据目录不会重复执行）
docker logs simple-chat-mysql

# 3.1 已有数据目录的环境需手工执行朋友圈建表与好友二维码字段脚本（可重复执行，不引入 Flyway）
docker exec -i simple-chat-mysql mysql -uroot -p123456 --default-character-set=utf8mb4 < db/moments.sql
docker exec -i simple-chat-mysql mysql -uroot -p123456 --default-character-set=utf8mb4 < db/friend-qr.sql

# 3.2 已有数据目录的环境需手工执行一对一视频通话建表脚本（可重复执行）
docker exec -i simple-chat-mysql mysql -uroot -p123456 --default-character-set=utf8mb4 < db/video-call.sql

# 4. 打包后端，产物在 simple-chat-parent/simple-chat-server/target/
cd simple-chat-parent
mvn -DskipTests package

# 5. 启动后端；数据库、Redis、MinIO、LiveKit 地址在 simple-chat-server/src/main/resources/application.yml 修改。
#    手机真机联调时，视频令牌里的 LiveKit 地址必须设为手机可达的宿主机 IP（与 gradle.properties 的 serverHost 一致）：
#    LIVEKIT_URL=ws://192.168.0.150:7880 java -Dfile.encoding=UTF-8 -jar simple-chat-server/target/simple-chat-server-1.0.0.jar
java -Dfile.encoding=UTF-8 -jar simple-chat-server/target/simple-chat-server-1.0.0.jar

# 6. 健康检查，返回 {"status":"UP"} 即启动成功；接口文档 http://127.0.0.1:8080/doc.html
curl -s http://127.0.0.1:8080/actuator/health

# 7. 冒烟验证：注册 carol（已存在时返回 40901，可跳过）
curl -s -X POST http://127.0.0.1:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"carol","password":"123456","nickname":"Carol"}'

# 8. 用 alice 登录并取出 accessToken；body 模式必须带 deviceId
TOKEN=$(curl -s -X POST http://127.0.0.1:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"grantType":"password","username":"alice","password":"123456","deviceId":"curl-device-001"}' \
  | python -c "import sys,json;print(json.load(sys.stdin)['data']['accessToken'])")

# 9. 带 token 查询当前用户，返回 alice 的资料
curl -s http://127.0.0.1:8080/api/auth/me -H "Authorization: Bearer $TOKEN"

# 10. 刷新：body 模式必须带同一个 deviceId；refresh 一次性轮换
curl -s -X POST http://127.0.0.1:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<登录响应中的 refreshToken>","deviceId":"curl-device-001"}'
```

`seed.sql` 创建两个测试账号，密码均为 `123456`：`alice`（昵称 Alice）、`bobby`（昵称 Bobby）。

### Android 客户端

以下命令在仓库根目录新开终端执行。`serverHost` 配置在 `simple-chat-android/gradle.properties`，默认 `192.168.0.150`；模拟器可用 `10.0.2.2`，手机需填开发机局域网 IP。

```bash
# 1. 编译 debug 包，产物在 app/build/outputs/apk/debug/app-debug.apk
cd simple-chat-android
./gradlew :app:assembleDebug

# 2. 安装到已连接的模拟器或手机
D:/Android/Sdk/platform-tools/adb.exe install -r app/build/outputs/apk/debug/app-debug.apk

# 3. 启动 App（包名 com.simplechat.app）
D:/Android/Sdk/platform-tools/adb.exe shell am start -n com.simplechat.app/.MainActivity
```

Android 端先启动后端（8080/8081）与 `simple-chat-livekit`；手机调试需与开发机同一 Wi-Fi，并放行 Windows 防火墙的 Java、8080、8081、7880、7881 及 50000-50100/udp。`deploy/livekit/dev.yaml` 的 `rtc.node_ip` 与后端 `LIVEKIT_URL` 中的 IP 都必须改为开发机局域网 IP（与 `serverHost` 一致）。Android Debug 端在取 LiveKit 令牌时，会把回环地址 `127.0.0.1` / `localhost` 自动替换为 `gradle.properties` 中的 `serverHost`；后端未设置 `LIVEKIT_URL` 时也能从真机连上宿主机 LiveKit。

## 配置说明

| 配置项 | 说明 | 默认值 |
| --- | --- | --- |
| `server.port` | 后端 HTTP 端口 | `8080` |
| `spring.datasource.url` | MySQL 连接串，库名 `simple_chat`（`MYSQL_HOST`/`MYSQL_PORT` 可覆盖） | `jdbc:mysql://127.0.0.1:33306/simple_chat?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true` |
| `spring.datasource.username` | MySQL 用户名 | `root` |
| `spring.datasource.password` | MySQL 密码 | `123456` |
| `spring.data.redis.host` | Redis 地址 | `127.0.0.1` |
| `spring.data.redis.port` | Redis 端口 | `36379` |
| `app.auth.secret` | auth-starter 签名密钥，至少 32 字节 | `simple-chat-dev-auth-secret-0123456789abcdef`（生产必须替换） |
| `app.auth.clients.app.path` | 登录/刷新/登出/会话接口前缀 | `/api/auth` |
| `app.auth.clients.app.access-ttl` | access token 有效期，最大 30 分钟 | `30m` |
| `app.auth.clients.app.refresh-idle-ttl` | refresh 空闲有效期 | `7d` |
| `app.auth.worker-id` / `datacenter-id` | 认证雪花 ID 实例号，多实例必须唯一（0~31） | `0` / `0` |
| `app.auth.captcha.enabled` | 滑块验证码开关；当前关闭 | `false` |
| `simple-chat.ws.port` | Netty WebSocket 端口 | `8081` |
| `simple-chat.ws.instance-id` | 实例标识，用于 consumer group 与 presence | `node-${server.port}` |
| `simple-chat.ws.stream-key` | 投递 Stream key | `im:dispatch` |
| `simple-chat.minio.endpoint` | MinIO 地址 | `http://127.0.0.1:39000` |
| `simple-chat.minio.bucket` | 媒体桶，启动时自动创建 | `simple-chat` |
| `simple-chat.friend.qr.secret` | 好友二维码 HMAC 签名密钥，生产必须替换 | `simple-chat-dev-friend-qr-secret-0123456789abcdef`（`FRIEND_QR_SECRET` 可覆盖） |
| `simple-chat.friend.qr.ttl` | 好友二维码有效期 | `7d` |
| `simple-chat.livekit.url` | 下发给 Android 的 LiveKit 信令地址，真机联调需为宿主机局域网 IP | `ws://127.0.0.1:7880`（`LIVEKIT_URL` 可覆盖） |
| `simple-chat.livekit.api-key` / `api-secret` | LiveKit API Key / Secret，需与 `deploy/livekit/dev.yaml` 的 `keys` 一致 | `devkey` / `simple-chat-dev-livekit-secret-0123456789`（`LIVEKIT_API_KEY` / `LIVEKIT_API_SECRET` 可覆盖） |
| `simple-chat.livekit.token-ttl-seconds` | LiveKit 加入令牌有效期（秒） | `600` |
| `simple-chat.call.ring-timeout-seconds` | 响铃超时秒数，超时由定时任务置为超时未接 | `30` |
| `simple-chat.call.lock-ttl-seconds` / `active-lock-ttl-seconds` | 用户通话占位锁 TTL（响铃 / 接通后，秒） | `60` / `14400` |
| `simple-chat.call.max-call-seconds` | 单次通话最长秒数，超过由定时任务兜底结束 | `14400` |
| `serverHost` | Android 访问的后端主机，配置在 `simple-chat-android/gradle.properties` | `192.168.0.150` |

后端配置支持环境变量覆盖：`MYSQL_HOST`、`MYSQL_PORT`、`MYSQL_USERNAME`、`MYSQL_PASSWORD`、`REDIS_HOST`、`REDIS_PORT`、`AUTH_SECRET`、`AUTH_WORKER_ID`、`AUTH_DATACENTER_ID`、`MINIO_ENDPOINT`、`MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY`、`WS_PORT`、`INSTANCE_ID`、`WS_STREAM_KEY`、`FRIEND_QR_SECRET`、`LIVEKIT_URL`、`LIVEKIT_API_KEY`、`LIVEKIT_API_SECRET`。

- 当前只配置了 `app` 一个认证端，`/api/auth` 的客户端根为 `/api`，starter 不会把 `/api/**` 绑定到 `ROLE_CLIENT_APP`；新增 web/admin 端时请把认证路径改为 `/api/{client}/auth`。
- 仓库按约定忽略 `db/`、`docs/`、`deploy/`；新环境需把 auth-starter 的 `db/auth.sql` 复制到 `db/` 后执行。

## 部署指南

```bash
# 1. 打包，产物在 simple-chat-parent/simple-chat-server/target/
cd simple-chat-parent
mvn clean package

# 2. 启动，日志写入 logs/simple-chat.log，按天 + 100MB 滚动，保留 30 天
cd ..
java -Dfile.encoding=UTF-8 -jar simple-chat-parent/simple-chat-server/target/simple-chat-server-1.0.0.jar
```

- 数据库脚本放在 `db/`，由人工执行，不引入 Flyway/Liquibase。
- 生产环境替换 `AUTH_SECRET`、MinIO 密钥与数据库密码，并在 Nginx 上启用 HTTPS/WSS。
- 旧 JWT 与新 access token 的签名密钥、claims 都不同，升级后旧 token 全部失效，客户端需要重新登录。
- 多实例部署时必须为每个实例注入唯一的 `AUTH_WORKER_ID` / `AUTH_DATACENTER_ID`（0~31），否则 `auth_refresh_token`/`auth_audit_log` 的雪花主键会冲突。
- `deploy/nginx.conf` 是 3 实例生产配置，upstream 中的 `app1`/`app2`/`app3` 按实际主机名修改。
- 朋友圈视频/大图上传依赖 `deploy/nginx.conf` 的 `client_max_body_size 64m` 与 `/api/media/` 的 `proxy_buffering off`；Spring 侧 `spring.servlet.multipart` 为单文件 60MB、单请求 64MB。Nginx 默认 1MB 会直接返回 413。

### 多实例部署

本机用 2 个实例 + Nginx 验证跨节点投递和故障重连。两个实例分别在独立终端启动，Nginx 启动命令在第三个终端执行。

```bash
# 1. 启动节点 1，HTTP 18080、WS 18081，instance-id 为 node-1
java -Dfile.encoding=UTF-8 -jar simple-chat-parent/simple-chat-server/target/simple-chat-server-1.0.0.jar \
  --server.port=18080 --simple-chat.ws.port=18081 --simple-chat.ws.instance-id=node-1 \
  --app.auth.worker-id=1 --app.auth.datacenter-id=0

# 2. 启动节点 2，HTTP 18082、WS 18083，instance-id 为 node-2
java -Dfile.encoding=UTF-8 -jar simple-chat-parent/simple-chat-server/target/simple-chat-server-1.0.0.jar \
  --server.port=18082 --simple-chat.ws.port=18083 --simple-chat.ws.instance-id=node-2 \
  --app.auth.worker-id=2 --app.auth.datacenter-id=0

# 3. 启动 Nginx，占用 8080/8081，挂载本机两实例配置
docker run -d --name sc-nginx -p 8080:8080 -p 8081:8081 \
  -v "$PWD/deploy/nginx.local.conf:/etc/nginx/nginx.conf:ro" nginx:1.27.0

# 4. 查看在线用户键；对返回的 im:online:{userId} 执行 SMEMBERS 可看到节点成员
docker exec simple-chat-redis redis-cli --scan --pattern "im:online:*"

# 5. 查看投递消费组，每个实例应有独立的 gw-{instanceId} 组
docker exec simple-chat-redis redis-cli XINFO GROUPS im:dispatch
```

Windows 下 Docker 挂载路径转换异常时，把 `-v` 的宿主机路径改成绝对路径 `d:/MyProducts/simple-chat/deploy/nginx.local.conf`。

验收口径：

- 两个客户端落到不同节点，`im:online:*` 对应 Set 中同时出现 `node-1:*` 与 `node-2:*`，经 Nginx 统一端口互发消息实时可达。
- 杀掉一个节点后，客户端重连落到另一节点，`GET /api/conversations/{id}/messages?afterSeq=` 补齐期间消息。
- 以 `--simple-chat.ws.instance-id=node-3` 新增实例后，Redis 中多出 `gw-node-3` 消费组，`XPENDING` 保持 0。
- 节点重启后由 `XAUTOCLAIM` 接管本组 PEL 中的挂起事件；各实例 consumer group 独立，永久下线节点的消息由客户端补拉兜底。

## 常见问题

**Q: 启动报 `Port 8080 was already in use`？**

A: 修改 `server.port`，或先确认是否有旧进程占用 8080。

**Q: 启动报 `Communications link failure`？**

A: 确认 `simple-chat-mysql` 容器已启动（`docker compose ps`）、33306 未被本机其他进程占用；改端口后同步修改 `spring.datasource.url` 或设置 `MYSQL_PORT`。

**Q: 上传返回 500，日志提示“MinIO 桶初始化失败，上传功能不可用”？**

A: 检查 `simple-chat.minio.endpoint` 与 access/secret key，确认 39000 端口可访问；桶 `simple-chat` 在启动时自动创建。

**Q: 调用 `PUT /api/users/me` 或 `POST /api/media` 返回 400？**

A: 这两个接口是幂等写接口，必须带 `Idempotency-Key`（8~128 位 `[A-Za-z0-9_-]`）与 `Content-Digest`（`sha-256=:<base64>:`）；重试时复用同一个 key 与摘要。

**Q: 幂等写接口返回 409？**

A: 同一 `Idempotency-Key` 正在处理中，稍后用同一 key 重试；首次结果超过 64KB 未缓存时也会返回 409。

**Q: 登出后原 token 还能用吗？**

A: 不能。登出会撤销整个会话族（`sid`），旧 access 立即返回 40110，对应的 refresh 也一并作废；不是只拉黑单个 token。

**Q: WebSocket 握手返回 401？**

A: 握手必须带 `Authorization: Bearer <access token>`；access 只有 30 分钟有效期，重连前先调 `/api/auth/refresh` 换新 access，并确认会话未因登出、改密或停用被撤销。REST 与 WS 的请求头是两套，别只给 REST 带。

**Q: 多实例下消息只在本节点收到？**

A: 检查各实例 `simple-chat.ws.instance-id` 是否唯一、`stream-key` 是否一致；每个实例应在 Redis 中有独立消费组 `gw-{instanceId}`（`XINFO GROUPS im:dispatch`），`XPENDING` 长期堆积说明消费线程异常。

**Q: 8081 端口被占用？**

A: 改 `simple-chat.ws.port` 或 `WS_PORT`；同一台机器上多实例必须使用不同 WS 端口，否则第二个实例启动失败。

**Q: 手机能安装 App，但登录失败或会话列表加载不出来？**

A: 先确认后端已启动且手机能访问开发机；`serverHost` 必须是开发机局域网 IP（模拟器可用 `10.0.2.2`），改完重新编译安装。Windows 防火墙需放行 Java 与 8080/8081。

**Q: 点击首页搜索、通讯录加号或设置条目没有反应？**

A: 通讯录搜索/加号已接入「添加朋友」（搜索用户、扫一扫、我的二维码）、用户资料页与「新的朋友」，设置页头像右侧二维码图标可进入「我的二维码」；群聊创建、个人资料编辑等其余 M6 条目仍是入口占位。

**Q: App 切到后台后为什么收不到本地通知？**

A: 当前通知是「进程内长连接 + 本地通知」，不是厂商推送。Android 15/16 会限制后台应用的网络能力，部分机型/模拟器会冻结缓存进程，WebSocket 随即断开，此时收不到消息也发不出通知；本机模拟器实测后台后 `10.0.2.2:8081` 连接被系统拒绝。生产环境必须接华为/小米/OPPO/vivo/荣耀、FCM/APNs 或极光/个推等厂商通道；本地通知只用于进程存活且网络可用的场景。

**Q: 为什么第一次播放语音会稍慢？**

A: `MediaPlayer` 的 HTTP 数据源无法携带 `Authorization`，`VoicePlayer` 会先用带登录态的 OkHttp 把语音下载到 `cacheDir`，再交给 `MediaPlayer` 播放；同一消息再次播放会命中本地缓存。

**Q: 图片消息上传失败或图片一直显示占位？**

A: 先确认后端 `/api/media` 可用、登录态未过期；图片下载同样需要 Bearer token，Coil 复用了 REST 的 OkHttp 拦截器与 401 自动刷新。若语音/图片超过服务端白名单或大小限制（图片 10MB、语音 5MB），会被拒绝。
