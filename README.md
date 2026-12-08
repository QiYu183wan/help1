# 邻时（Help）——社区技能互助与微服务平台

前后端分离的课程设计项目。用户发布 15–60 分钟的短时技能互助需求，平台完成「发布 → 匹配 → 邀约 → 履约 → 双方确认 → 双向评价」闭环，不涉及在线支付。

- 后端：Java 17 + Spring Boot 3.2.5 + Spring Security + JWT + MyBatis + MySQL 8 + Redis
- 前端：Vue 3 + JavaScript + Vite 5 + Vue Router 4 + Pinia 2 + Axios + Element Plus
- 文档：Springdoc OpenAPI / Swagger UI
- 部署：Docker Compose + Nginx
- 测试：Spring Boot Test（JUnit 5 + MockMvc）、Vitest、JMeter 压测
- 监控：Spring Boot Actuator + Prometheus

> 说明：需求第三条的文字与 5.1「Axios 请求拦截器」「管理员看板可使用 Element Plus」存在冲突。本项目按后者理解：**不使用 TypeScript，使用 Vite、Vue Router、Pinia、Axios、Element Plus**。

---

## 1. 技术版本与选择理由

| 组件 | 版本 | 选择理由 |
| --- | --- | --- |
| Java | 17 | Spring Boot 3 的最低要求，LTS，课程环境常用 |
| Spring Boot | 3.2.5 | 3.2.x 稳定版本， starter 生态完整 |
| Spring Security | Boot 管理（6.2.x） | 与 Boot 3 对齐，方法级 + URL 级授权 |
| MyBatis Starter | 3.0.3 | 支持 Boot 3；XML 写 SQL 便于答辩展示 |
| MySQL | 8.0 | 支持 utf8mb4、CHECK、窗口函数与成熟索引能力 |
| Redis | 7 | 缓存分类、公告、需求详情和统计 |
| JJWT | 0.12.5 | 与 Java 17 兼容，API 简洁 |
| Springdoc | 2.5.0 | 与 Boot 3.2 兼容，自动生成 Swagger UI |
| Vue | 3.4.21 | Composition API，课程要求 |
| Vite | 5.2.8 | 开发服务器与构建工具，代理后端接口 |
| Vue Router | 4.3.0 | 官方路由，配合守卫做登录/管理员控制 |
| Pinia | 2.1.7 | Vue 3 官方推荐状态管理，维护登录态 |
| Axios | 1.6.8 | 拦截器统一注入 JWT、处理 401 刷新 |
| Element Plus | 2.6.3 | 表单、表格、弹窗等组件，减少重复 UI 代码 |
| Vitest | 1.6.1（`^1.5.0`） | 与 Vite 共用配置，测试工具函数 |
| JMeter | 5.6.3 | 课程要求的性能测试工具 |
| Prometheus | 2.53.0 | 抓取 Actuator 指标 |
| Nginx | 1.27 | 托管前端静态文件并反向代理 `/api` |

---

## 2. 项目结构

```text
help/
├─ backend/                     Spring Boot 后端
│  ├─ src/main/java/com/help/
│  │  ├─ common/                统一响应、异常、状态机、枚举
│  │  ├─ config/                Security、Jackson、OpenAPI、匹配权重
│  │  ├─ controller/            Auth/User/Request/Invitation/Record/Admin...
│  │  ├─ dto/                   请求与响应对象
│  │  ├─ entity/                MyBatis 实体
│  │  ├─ mapper/                Mapper 接口
│  │  ├─ security/              JWT、UserDetails、鉴权入口
│  │  └─ service/               业务接口与实现
│  ├─ src/main/resources/
│  │  ├─ application.yml
│  │  ├─ logback-spring.xml
│  │  └─ mapper/*.xml           MyBatis XML
│  ├─ src/test/java/com/help/   单元测试与接口集成测试
│  ├─ Dockerfile
│  └─ pom.xml
├─ frontend/                    Vue 3 前端
│  ├─ src/
│  │  ├─ api/                   Axios 实例与接口封装
│  │  ├─ components/            头部、需求卡片、空状态
│  │  ├─ router/                路由与守卫
│  │  ├─ stores/                登录态
│  │  ├─ styles/                全局样式与响应式
│  │  ├─ utils/                 格式化、字典、token
│  │  └─ views/                 15 个页面
│  ├─ Dockerfile
│  ├─ package.json
│  └─ vite.config.js
├─ sql/
│  ├─ 01_schema.sql             建库建表、索引、约束
│  └─ 02_init_data.sql          演示数据
├─ deploy/nginx.conf            生产环境静态托管与反代
├─ prometheus/prometheus.yml    抓取配置
├─ jmeter/                      JMeter 测试计划与账号 CSV
├─ docs/                        设计报告、运行与验收说明
├─ docker-compose.yml
├─ .env.example
└─ README.md
```

---

## 3. 角色与权限边界

| 角色 | 能力 |
| --- | --- |
| 游客 GUEST | 浏览需求列表/详情、公告、公开用户主页；不能发布、邀约、评价 |
| 注册用户 USER | 维护资料/技能/可用时间；发布求助或提供帮助；搜索筛选；发起/接受/拒绝/撤回邀约；确认完成；双向评价；举报 |
| 管理员 ADMIN | 用户禁用/恢复、需求隐藏/恢复、举报处理、技能分类、公告、统计看板 |

- “求助方/帮助方”是业务中的动态身份，不是系统角色。
- 管理员接口同时受 `SecurityFilterChain` 的 `/api/admin/**` 规则和 `@PreAuthorize("hasRole('ADMIN')")` 保护，前端隐藏按钮不是权限边界。
- 用户只能操作自己的需求、邀约、记录和评价；服务层逐条校验归属。

---

## 4. 核心状态机

```text
需求：
PENDING_MATCH → INVITING / CANCELLED / HIDDEN
INVITING      → PENDING_MATCH / IN_PROGRESS / CANCELLED / HIDDEN
IN_PROGRESS   → COMPLETED
HIDDEN        → PENDING_MATCH
COMPLETED / CANCELLED 为终态

邀约：
PENDING → ACCEPTED / REJECTED / WITHDRAWN
ACCEPTED → COMPLETED
REJECTED / WITHDRAWN / COMPLETED 为终态

互助记录：
IN_PROGRESS → PENDING_CONFIRM → COMPLETED
```

所有变更先经过 `com.help.common.StateMachines`，非法跳转返回 HTTP 409 / 业务码 40900。

---

## 5. 匹配规则

| 维度 | 权重 | 说明 |
| --- | --- | --- |
| 技能分类 | 40 | 用户技能分类与需求分类一致 |
| 技能标签 | 20 | 按标签重合比例计分，封顶 20 |
| 服务方式 | 15 | 完全一致得满分；一方为 BOTH 得 10 |
| 可用时间 | 15 | 同星期时间段重合分钟数 / 需求时长，封顶 15 |
| 社区 | 10 | 同社区 10；同城不同社区 3 |

总分封顶 100，结果同时返回中文推荐原因。权重在 `application.yml` 的 `help.match.weights.*` 中配置，单元测试见 `MatchServiceImplTest`。

---

## 6. 本地运行（不使用 Docker）

### 6.1 前置条件

- JDK 17（必须是 17；JDK 11 无法启动 Spring Boot 3）
- Maven 3.9+
- MySQL 8.0，root 密码默认 `123456`（可通过环境变量覆盖）
- Redis 7（默认 `localhost:6379`）
- Node.js 18+ 与 npm

### 6.2 初始化数据库

在项目根目录执行：

```powershell
mysql -uroot -p123456 --default-character-set=utf8mb4 -e "source sql/01_schema.sql"
mysql -uroot -p123456 --default-character-set=utf8mb4 -e "source sql/02_init_data.sql"
```

脚本会创建 `help` 库；重复执行会重建表并恢复演示数据。

### 6.3 启动后端

```powershell
cd backend
mvn spring-boot:run
```

或：

```powershell
mvn clean package -DskipTests
java -jar target/help-backend-1.0.0.jar
```

如需覆盖数据库配置：

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/help?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="123456"
$env:REDIS_HOST="localhost"
java -jar target/help-backend-1.0.0.jar
```

- API：`http://localhost:8080`
- Swagger UI：`http://localhost:8080/swagger-ui/index.html`
- 健康检查：`http://localhost:8080/actuator/health`
- Prometheus 指标：`http://localhost:8080/actuator/prometheus`

### 6.4 启动前端

```powershell
cd frontend
npm install
npm run dev
```

访问 `http://localhost:5173`。Vite 已把 `/api` 与 `/actuator` 代理到 `http://127.0.0.1:8080`。

### 6.5 演示账号

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| `admin` | `Admin@123456` | 管理员 |
| `xiaoyu` | `User@123456` | 普通用户 |
| `chenbo`、`wangfang`、`liqiang`、`zhaomin`、`sunhao` | `User@123456` | 普通用户 |

---

## 7. Docker Compose 部署

```powershell
Copy-Item .env.example .env
docker compose up -d --build
```

| 服务 | 地址 |
| --- | --- |
| 前端 | `http://localhost:8081` |
| 后端 | `http://localhost:8080` |
| Swagger | `http://localhost:8080/swagger-ui/index.html` |
| Prometheus | `http://localhost:9090` |
| MySQL | `127.0.0.1:3307`（容器内 3306） |
| Redis | `127.0.0.1:6379` |

说明：

- MySQL 宿主端口使用 3307，避免与本机 3306 冲突。
- 首次启动会自动执行 `sql/` 下的两个脚本。
- Compose 配置已用独立 Compose 二进制执行 `config` 校验通过；当前开发机没有 Docker 守护进程，因此容器未实际启动。首次部署请查看 `docker compose logs -f`。

---

## 8. 测试

### 8.1 后端

```powershell
cd backend
mvn test
```

- `StateMachinesTest`：需求/邀约/记录状态流转（6 个用例）
- `MatchServiceImplTest`：匹配评分与候选过滤（2 个用例）
- `HelpFlowIntegrationTest`：真实 Spring 上下文 + MockMvc + MySQL/Redis，覆盖注册、登录、发布、邀约、接受、双方确认、双向评价、举报、管理员处理、重复注册、游客 401、越权 403（5 个用例）
- 集成测试使用 `@Transactional`，执行后回滚；**需要本地 MySQL/Redis 已启动并导入初始化 SQL**。

### 8.2 前端

```powershell
cd frontend
npm test
```

当前覆盖格式化函数与业务字典，共 6 个用例。

### 8.3 JMeter

已实际执行 20 线程 × 5 循环、共 500 个请求：平均 27.32 ms，P90 68 ms，P95 89 ms，P99 291.6 ms，吞吐量 51.73 req/s，错误率 0%。详细分接口结果与原始报告见 [jmeter/README.md](jmeter/README.md) 和 `jmeter/report/index.html`。

### 8.4 Prometheus

见 [prometheus/README.md](prometheus/README.md)。已实际验证 `/actuator/prometheus` 返回 200。

---

## 9. Redis 缓存设计

| Key | 内容 | TTL | 失效 |
| --- | --- | --- | --- |
| `help:category:all` | 技能分类列表 | 30 分钟 | 管理员新增/修改分类后删除 |
| `help:announcement:published` | 已发布公告 | 10 分钟 | 公告发布/下线/编辑后删除 |
| `help:request:detail:{id}` | 需求详情 | 5 分钟 | 编辑/取消/隐藏/恢复/状态变更后删除 |
| `help:stats` | 管理统计 | 1 分钟 | 自然过期，写操作后由 TTL 兜底 |

- 序列化：Jackson JSON。
- 降级：`CacheService` 捕获 Redis 连接异常，记录 warn 日志并回源数据库；Redis 不可用时业务仍可用，只是失去缓存收益。
- 需求详情缓存命中后仍做轻量状态校验，避免隐藏/取消后继续返回旧数据。

---

## 10. 接口约定

统一响应：

```json
{ "code": 0, "message": "success", "data": {}, "timestamp": "2026-12-05 13:00:00" }
```

分页：

```json
{ "list": [], "total": 0, "page": 1, "size": 10, "totalPages": 0 }
```

主要错误码：

| code | HTTP | 含义 |
| --- | --- | --- |
| 0 | 200 | 成功 |
| 40001 | 400 | 参数校验失败 |
| 40002 | 400 | 用户名或密码错误 |
| 40100 | 401 | 未登录或令牌无效 |
| 40101 | 401 | 令牌过期 |
| 40300 | 403 | 无权限 |
| 40301 | 403 | 账号被禁用 |
| 40400 | 404 | 资源不存在 |
| 40900 | 409 | 状态冲突 |
| 40901 | 409 | 重复操作或数据冲突 |
| 50000 | 500 | 服务器内部错误 |

---

## 11. 安全说明

- 密码使用 BCrypt 哈希存储，不保存明文。
- JWT 使用 HS256，accessToken 2 小时、refreshToken 7 天；前端 401 时静默刷新一次，失败回登录页。
- 角色授权在 Spring Security 过滤器链和方法级注解双重实现。
- 请求 DTO 使用 Bean Validation；全局异常处理器统一输出错误码。
- 核心表逻辑删除/状态保留，不物理删除历史记录。
- 日志不输出密码、JWT 或完整手机号。
- SQL 注入：MyBatis 使用 `#{}` 参数绑定；动态排序字段做白名单。
- XSS：前端默认转义，后端不返回 HTML；富文本未开放。
- CSRF：JWT 放在 Authorization 头，不使用 Cookie 会话，因此关闭 CSRF；如改为 Cookie 存储需重新启用防护。

---

## 12. 已知限制

- Docker Compose 仅完成配置校验，容器未实际启动（开发机无 Docker 守护进程）。
- JMeter 已执行，但结果仅代表本机单实例、开发数据量，不代表生产容量。
- 没有在线支付、即时聊天、地图定位；这些不在课程设计范围内。
- 匹配为规则评分，不含大模型语义匹配。
- 前端 Element Plus 为全量引入，生产构建主包较大，可后续按需引入。
- 当前未实现 refreshToken 服务端吊销列表；退出登录由前端清除令牌。

---

## 13. 相关文档

- [全栈项目设计报告](docs/全栈项目设计报告.md)
- [运行与验收步骤](docs/运行与验收.md)
- [JMeter 说明](jmeter/README.md)
- [Prometheus 说明](prometheus/README.md)
- 系统截图：`docs/screenshots/`（19 张，实际运行页面与 Prometheus Targets）
- 数据库脚本：[01_schema.sql](sql/01_schema.sql)、[02_init_data.sql](sql/02_init_data.sql)
