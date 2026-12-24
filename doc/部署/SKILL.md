---
name: jeeagile-deploy
description: 一键远程部署 JeeAgile 到阿里云服务器 121.196.157.216（CentOS 7，nginx 6688 端口）。构建 Spring Boot 后端 jar、Vue3 前端 dist、Python AI 服务（jeeagile-ai-python），上传到 /jeeagile 并重启 Java(9901) 与 uvicorn(8100)，验证外网 http://www.jeeagile.vip:6688。Use when 用户要求部署、上线、发布、一键部署、更新服务器，或代码调整后需要同步到远程服务器时。
---

# JeeAgile 远程一键部署

## 快速开始

在仓库根目录执行（本地 macOS，脚本用 expect 自动输入密码）：

```bash
bash "doc/部署/scripts/deploy.sh"                   # 全量：后端 + 前端 + AI
bash "doc/部署/scripts/deploy.sh" --backend         # 仅后端（mvn → jar → 重启 Java 9901）
bash "doc/部署/scripts/deploy.sh" --frontend        # 仅前端（vite → dist → /jeeagile/jeeagile-demo）
bash "doc/部署/scripts/deploy.sh" --ai              # 仅 AI（jeeagile-ai-python → 重启 uvicorn 8100）
bash "doc/部署/scripts/deploy.sh" --frontend --ai   # 可组合多个开关
```

可用环境变量覆盖：`DEPLOY_HOST`（默认 121.196.157.216）、`DEPLOY_PASS`（默认 JeeAgile@2021）。

> 沙箱提示：expect 需要 pty，在 Qoder 沙箱内执行会报 "no more ptys"，需在沙箱外运行（required_permissions=all）或由用户在终端直接执行。

## 脚本组成

| 文件 | 作用 |
|---|---|
| `scripts/deploy.sh` | 本地入口：构建 → 打包 → 上传 → 触发远端 → 验证 |
| `scripts/remote_stage.sh` | 上传到服务器 `/tmp/remote_stage.sh` 执行：备份旧产物 → 替换 → 重启服务 |
| `scripts/ssh.exp` / `scripts/scp.exp` | expect 密码包装（`DEPLOY_HOST` / `DEPLOY_PASS` 环境变量） |

## 部署流程

1. **后端构建**：`mvn -pl jeeagile-module/jeeagile-demo/jeeagile-demo-web -am clean package -DskipTests`（root pom，JDK 8 编译）
   → 产物 `jeeagile-module/jeeagile-demo/jeeagile-demo-web/target/jeeagile-demo-web-3.0.0.jar`
2. **前端构建**：`cd jeeagile-vue3-ui && npm run build:prod`（vite build）→ `dist/`
3. **AI 打包**：`jeeagile-ai-python/{app,config,requirements.txt,run.sh}`（排除 .venv / .env / logs / tests / `__pycache__`）
4. **远端替换**（`remote_stage.sh`，备份在 `/jeeagile/backup/<时间戳>/`）：
   - 后端：旧 jar 移入备份 → 新 jar 落位 → `pkill -9` 旧进程 → `setsid nohup java -Xms256m -Xmx512m -XX:MaxNewSize=64m -jar jeeagile-demo-web-3.0.0.jar --application.log.home=/data/log --spring.profiles.active=prod`（cwd=/jeeagile）
   - 前端：旧 `/jeeagile/jeeagile-demo` 移入备份 → 解压新 dist → 清理 `._*` 残留
   - AI：旧 `app` 打包备份 → 增量解压覆盖 `/jeeagile/jeeagile-ai` → 重启 `./run.sh`（uvicorn 127.0.0.1:8100）
5. **验证**（外网经 nginx 6688，脚本自动轮询）：
   - `GET http://www.jeeagile.vip:6688/` → 200（前端）
   - `POST http://www.jeeagile.vip:6688/prod-api/system/kaptcha/image` → 200（Java 启动 30-60s，轮询 150s）
   - `GET http://www.jeeagile.vip:6688/prod-ai-api/readyz` → 200（mysql/postgres/pgvector 全 true）

## 注意事项

- **配置文件常驻服务器，切勿覆盖**：`/jeeagile/application-prod.properties`（含 agile.ai.* 密钥）、`/jeeagile/jeeagile-ai/.env`（全部 127.0.0.1）。AI 打包已排除 `.env`；后续部署无需再动配置文件。
- **验证域名用 `http://www.jeeagile.vip:6688`**：`demo.jeeagile.vip` 是阿里云 URL 转发（frameset），curl 只能拿到跳转页。
- **服务器 CentOS 7（glibc 2.17）**：
  - Python 3.12.8 在 `/opt/miniconda3`（软链 `/usr/local/bin/python3`），AI 依赖在 `/jeeagile/jeeagile-ai/.venv`
  - requirements.txt 有新增依赖时需在服务器 `.venv` 手动安装（`-i https://mirrors.aliyun.com/pypi/simple/`）；新版 numpy/greenlet 只有 manylinux_2_28 wheel 会编译失败，须固定 `numpy==1.26.4`、`greenlet==3.1.1`
- **回滚**：每次部署的旧产物在 `/jeeagile/backup/<时间戳>/`（旧 jar、`frontend-old/`、`ai-app-old.tar.gz`），可手工恢复。
- **服务器重启后服务不自启**（均为 nohup 后台）：手工执行 `cd /jeeagile && ./start.sh` 与 `cd /jeeagile/jeeagile-ai && ./run.sh`。
- 想改动 nginx / 数据库 / 密钥等一次性配置时，先读 [reference.md](reference.md)。
