# realworld-springboot

一个仿 RealWorld 的博客后端 API，基于 Spring Boot 3 + Spring MVC + JdbcTemplate + H2 实现，包含 JWT 认证、文章、标签、评论、收藏、关注和管理员接口。

## 技术栈

- Java 17+
- Spring Boot 3.5（spring-boot-starter-web、spring-boot-starter-jdbc）
- H2 数据库（文件模式，启动时由 `schema.sql` 自动建表）
- JJWT 0.12（HS256）
- BCrypt 密码哈希（spring-security-crypto）
- Maven

## 功能

- 用户注册、登录、查询/修改个人资料
- JWT 认证，接口通过 `Authorization: Token <token>` 携带凭证
- 文章增删改查、按标签/作者/收藏者过滤、分页、关注流
- 标签列表
- 评论增删查
- 收藏 / 取消收藏（幂等）
- 关注 / 取消关注、查看用户主页
- 管理员查看用户列表（`role = ADMIN`）

## 快速开始

### 1. 环境要求

- JDK 17 及以上
- 无需预装 Maven，可直接使用项目自带的 `mvnw`

### 2. 配置 JWT 密钥（必填）

应用启动时会校验 `JWT_SECRET`，要求至少 32 字节，未配置会启动失败。

PowerShell：

```powershell
$env:JWT_SECRET = -join (1..64 | ForEach-Object { '{0:x}' -f (Get-Random -Maximum 16) })
```

Bash：

```bash
export JWT_SECRET=$(openssl rand -hex 32)
```

### 3. 启动

Windows：

```powershell
.\mvnw.cmd spring-boot:run
```

macOS / Linux：

```bash
./mvnw spring-boot:run
```

启动后服务地址为 `http://localhost:3000`。

### 4. 运行测试

```bash
mvn test
```

测试使用 `src/test/resources/application.yml` 中的内存数据库和测试专用密钥，不依赖环境变量，也不会读写本地数据文件。

## 配置说明

配置文件：`src/main/resources/application.yml`

| 配置项 | 说明 | 默认值 |
| --- | --- | --- |
| `server.port` | 服务端口 | `3000` |
| `spring.datasource.url` | H2 数据源 | `jdbc:h2:file:./demo1;AUTO_SERVER=TRUE` |
| `spring.sql.init.mode` | 启动时执行建表脚本 | `always` |
| `app.jwt.secret` | JWT 签名密钥，至少 32 字节 | 取自环境变量 `JWT_SECRET` |
| `app.jwt.expire-seconds` | token 有效期（秒） | `86400` |
| `app.cors.allowed-origin` | 允许跨域的前端地址 | `http://127.0.0.1:8080` |

数据库文件为项目根目录下的 `demo1.mv.db`，已在 `.gitignore` 中排除，请勿提交。

## 认证方式

除公开接口外，所有 `/api/**` 接口都需要请求头：

```http
Authorization: Token <JWT>
```

公开接口（无需登录）：

- `POST /api/users`
- `POST /api/users/login`
- `GET /api/articles`
- `GET /api/articles/{slug}`
- `GET /api/articles/{slug}/comments`
- `GET /api/profiles/{username}`
- `GET /api/tags`

`GET /api/articles`、`GET /api/articles/{slug}` 等接口带上 token 时，返回结果中的 `favorited` 和 `author.following` 会按当前用户计算；不带 token 时 `favorited` 为 `false`。

## 接口一览

### 用户与认证

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/users` | 注册，成功返回 `201` |
| POST | `/api/users/login` | 登录 |
| GET | `/api/user` | 获取当前用户 |
| PUT | `/api/user` | 修改当前用户资料 |
| GET | `/api/admin/users` | 用户列表，仅管理员 |

### 文章与标签

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/articles` | 文章列表，支持 `limit`、`offset`、`tag`、`author`、`favorited` |
| GET | `/api/articles/feed` | 关注的人的文章，需要登录 |
| GET | `/api/articles/{slug}` | 文章详情 |
| POST | `/api/articles` | 发布文章，成功返回 `201` |
| PUT | `/api/articles/{slug}` | 更新文章，仅作者 |
| DELETE | `/api/articles/{slug}` | 删除文章，仅作者，成功返回 `204` |
| POST | `/api/articles/{slug}/favorite` | 收藏 |
| DELETE | `/api/articles/{slug}/favorite` | 取消收藏 |
| GET | `/api/tags` | 标签列表 |

### 评论

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/articles/{slug}/comments` | 评论列表 |
| POST | `/api/articles/{slug}/comments` | 发表评论 |
| DELETE | `/api/articles/{slug}/comments/{id}` | 删除评论，仅评论作者 |

### 关注

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/profiles/{username}` | 用户主页 |
| POST | `/api/profiles/{username}/follow` | 关注 |
| DELETE | `/api/profiles/{username}/follow` | 取消关注 |

## 错误响应

业务异常统一返回如下结构：

```json
{
  "errors": {
    "field": ["message"]
  }
}
```

常见状态码：

| 状态码 | 含义 |
| --- | --- |
| 400 | 请求体或参数格式错误 |
| 401 | 未登录、token 缺失/过期/非法 |
| 403 | 已登录但无权限 |
| 404 | 资源不存在 |
| 405 | 请求方法不支持 |
| 409 | 用户名或邮箱冲突 |
| 415 | 请求内容类型不支持 |
| 422 | 字段校验失败 |
| 500 | 服务端异常 |

## 目录结构

```text
src/main/java/com/example/demo
├── Application.java          # 启动类、拦截器与 CORS 配置
├── common                    # 业务异常与全局异常处理
├── Entity                    # User / Article / Comment
├── service                   # 业务与 JDBC 访问
└── web                       # Controller 与 JWT/管理员拦截器

src/main/resources
├── application.yml           # 应用配置
└── schema.sql                # 建表脚本，启动时自动执行
```

## 数据表

- `users`：用户，含 `role`（`USER` / `ADMIN`）
- `articles`：文章，`slug` 唯一
- `article_tags`：文章标签，联合主键
- `comments`：评论，随文章级联删除
- `favorites`：收藏关系，联合主键保证幂等
- `follows`：关注关系，限制不能关注自己

管理员账号需要手动设置：

```sql
UPDATE users SET role = 'ADMIN' WHERE username = 'your-name';
```

## 已知限制

- 文章列表和关注流存在 N+1 查询：作者、标签按条查询，数据量大时可改为批量查询
- 修改标题不会重新生成 slug
- 评论列表的 `author.following` 按条查询关注关系
- 分页只支持 `limit` / `offset`，未返回总页数

## 安全提示

- 不要提交 `demo1.mv.db`、`demo1.trace.db`、`.idea`、`target` 等本地文件
- 生产环境请使用独立的 `JWT_SECRET`，不要写死在配置文件里
- 日志中不要打印密码或完整 token
