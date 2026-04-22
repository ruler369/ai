# ResearchOS 阿里云 + 宝塔一键部署说明

本文档说明如何在阿里云 ECS + 宝塔环境中，通过 `deploy.sh` 一键完成代码拉取、前端构建、后端打包和 systemd 服务部署。

## 1. 部署前准备

如果服务器还是空环境，先把 `bootstrap-server.sh` 通过宝塔文件管理器、WinSCP 或 `scp` 上传到服务器，再运行环境引导脚本：

```bash
sudo bash bootstrap-server.sh
```

它会自动根据服务器上的包管理器安装 Git、Java 17、Node.js、npm 和 Maven。  
安装完成后，再继续下面的部署流程。

请先确认服务器已安装以下工具：

- Git
- Java 17 或更高版本
- Node.js 18 或更高版本
- npm
- Maven
- systemd

可用下面命令快速检查：

```bash
git --version
java -version
node -v
npm -v
mvn -v
systemctl --version
```

如果你使用宝塔面板，通常还需要确认站点 Nginx 已经创建，并且准备好域名解析。

## 2. 放置项目代码

两种方式都可以：

1. 首次部署时，直接让脚本从 Git 仓库拉取代码。
2. 也可以先手动把仓库克隆到服务器，再运行脚本做更新和构建。

推荐做法是把项目放在：

```text
/www/wwwroot/researchos
```

## 3. 配置生产环境变量

先把模板复制成正式环境文件：

```bash
cp deploy.env.example /www/wwwroot/researchos/.deploy.env
chmod 600 /www/wwwroot/researchos/.deploy.env
```

然后编辑 `/www/wwwroot/researchos/.deploy.env`，至少确认这些项已正确填写：

- `APP_DB_URL`
- `APP_DB_USERNAME`
- `APP_DB_PASSWORD`
- `APP_AI_API_KEY`
- `APP_JWT_SECRET`
- `APP_STORAGE_ROOT`

其中：

- 数据库连接用于 MySQL
- AI Key 用于大模型调用
- JWT Secret 用于登录鉴权
- 存储目录用于论文、附件和运行数据

如果你没有自定义存储目录，默认使用：

```text
/www/wwwroot/researchos/storage
```

## 4. 执行一键部署

首次部署时使用仓库地址作为参数：

```bash
sudo bash deploy.sh <repo-url>
```

如果项目已经在服务器上，只想重新拉取并构建，直接执行：

```bash
sudo bash deploy.sh
```

脚本会自动完成以下步骤：

1. 读取 `.deploy.env`
2. 更新或克隆 Git 仓库
3. 执行前端 `npm ci`
4. 执行前端 `npm run build`
5. 将 `frontend/dist` 同步到后端静态资源目录
6. 执行 `mvn -DskipTests clean package`
7. 生成或刷新 `systemd` 服务
8. 重启 `researchos` 服务

## 5. 宝塔 Nginx 反向代理

宝塔站点只需要把域名反代到本机 `8080` 端口即可。因为前端静态资源已经被打包进 Spring Boot，所以不需要单独部署前端站点。

推荐参考下面的 Nginx 配置：

```nginx
location /ws/ {
    proxy_pass http://127.0.0.1:8080;
    proxy_http_version 1.1;
    proxy_set_header Upgrade $http_upgrade;
    proxy_set_header Connection "upgrade";
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
}

location /api/chat/stream {
    proxy_pass http://127.0.0.1:8080;
    proxy_http_version 1.1;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
    proxy_buffering off;
    proxy_cache off;
    chunked_transfer_encoding on;
}

location / {
    proxy_pass http://127.0.0.1:8080;
    proxy_http_version 1.1;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
}
```

说明：

- `/ws/` 用于 WebSocket 协作连接
- `/api/chat/stream` 用于 AI 流式输出，必须关闭缓冲
- `/` 覆盖其余前端页面和 API 请求

## 6. 服务管理

部署完成后，常用命令如下：

```bash
systemctl status researchos
journalctl -u researchos -f
systemctl restart researchos
systemctl stop researchos
systemctl start researchos
```

如果你修改了代码，只需要在服务器上再次执行：

```bash
sudo bash deploy.sh
```

脚本会自动 `git pull`、重新构建并重启服务。

## 7. 失败排查

如果部署失败，优先检查以下几项：

1. `.deploy.env` 是否存在
2. 数据库是否可以访问
3. `APP_AI_API_KEY` 是否有效
4. `java`、`node`、`npm`、`mvn` 是否在 PATH 中
5. 宝塔 Nginx 是否正确反代到 `127.0.0.1:8080`

如果服务启动后页面无法打开，先查看日志：

```bash
journalctl -u researchos -f
```

如果是前端构建失败，通常会在 `frontend` 目录的依赖安装或构建阶段报错。

## 8. 小结

这套部署方式的特点是：

- 代码由服务器主动拉取
- 前端和后端在同一条构建链路中完成
- 运行时通过 `systemd` 常驻
- 宝塔只负责域名和反向代理

这样做的好处是结构简单、可重复部署、适合答辩演示和后续维护。
