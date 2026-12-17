# SpeedEmulatorAdmin

Java Spring Boot 后台 Web/B/S + REST API，用于管理 SpeedEmulator 前台账号、银行授权、单点登录、登录日志，并给 WPF 前台提供 JWT 登录 API。

## 技术栈

- Java 17
- Spring Boot 3.3
- Thymeleaf 后台页面
- Spring MVC REST API
- Spring Data JPA
- MySQL 默认数据库
- H2 local profile 仅用于本机快速演示

## 核心规则

- 前台账号密码入库使用 MD5。
- 历史 BCrypt 密码可登录一次，登录成功后自动迁移为 MD5。
- `machineCode` 仅用于登录审计，不限制登录电脑。
- 同一账号只允许一个有效会话；后一次登录会自动使前一次登录失效。
- 前台每 5 秒发送在线心跳，旧会话在下一次心跳时退出登录。
- 登录成功返回 JWT，后续前台 API 使用 `Authorization: Bearer <token>`。
- 后台可停用账号、强制下线当前会话、重置前台账号密码。

## Docker 部署启动

Docker Compose 会同时启动 MySQL 和后台 Web：

```powershell
cd D:\Projects\SpeedEmulatorAdmin
$env:JAVA_HOME="D:\Projects\SpeedEmulatorAdmin\.tools\jdk"
$env:Path="$env:JAVA_HOME\bin;D:\Projects\SpeedEmulatorAdmin\.tools\maven\bin;$env:Path"
mvn -q -DskipTests package
docker compose up -d --build
```

启动后访问：

- 后台：http://localhost:8088/login
- MySQL：localhost:3307

Docker 内置数据库账号：

- 数据库：speed_emulator_admin
- 用户名：speed
- 密码：speed123456
- Root 密码：root123456

查看日志：

```powershell
docker compose logs -f web
```

停止服务：

```powershell
docker compose down
```

## 本机运行

本机没有全局 Java/Maven 时，可以使用项目内 `.tools`：

```powershell
$env:JAVA_HOME="D:\Projects\SpeedEmulatorAdmin\.tools\jdk"
$env:Path="$env:JAVA_HOME\bin;D:\Projects\SpeedEmulatorAdmin\.tools\maven\bin;$env:Path"
```

默认连接 MySQL。先创建数据库：

```sql
CREATE DATABASE speed_emulator_admin DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

使用默认连接启动：

```powershell
mvn spring-boot:run
```

无 MySQL 时，可用本地演示库启动：

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

## 访问地址

- 后台登录页：http://localhost:8088/login
- 后台首页：http://localhost:8088/admin/home
- 登录用户管理：http://localhost:8088/admin/accounts
- 银行管理：http://localhost:8088/admin/banks
- 登录日志：http://localhost:8088/admin/logs
- API 文档：http://localhost:8088/swagger-ui/index.html

默认后台账号：

- 用户名：admin
- 密码：admin@123~!

默认前台演示账号：

- 账号：demo@qq.com
- 密码：Aa123456!

## 前台登录 API

```http
POST /api/front/login
Content-Type: application/json

{
  "account": "demo@qq.com",
  "password": "Aa123456!",
  "machineCode": "DESKTOP-001"
}
```

登录成功返回：

```json
{
  "success": true,
  "message": "ok",
  "data": {
    "token": "JWT_TOKEN",
    "tokenType": "Bearer",
    "expiresAt": "2026-06-24T10:00:00",
    "accountId": 1,
    "account": "demo@qq.com",
    "displayName": "演示前台账号",
    "machineCode": "DESKTOP-001",
    "authorizedBanks": []
  }
}
```

## JWT 验证 API

```http
GET /api/front/session
Authorization: Bearer JWT_TOKEN
```
