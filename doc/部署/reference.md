# JeeAgile 生产部署环境参考（2026-12-24 首次部署快照）

## 服务器

| 项 | 值 |
|---|---|
| IP / 用户 | 121.196.157.216 / root（密码 JeeAgile@2021） |
| 系统 | CentOS 7.9（内核 3.10，glibc 2.17） |
| 运行时 | OpenJDK 11（跑 Java 8 字节码）、Python 3.12.8（`/opt/miniconda3`）、nginx 1.20.1 |
| 对外访问 | http://www.jeeagile.vip:6688 （DNS 指向本机）；demo.jeeagile.vip 为阿里云 URL 转发 frameset → 该地址，验证时不要用它 |

## 目录布局（服务器）

```
/jeeagile/
├── application-prod.properties        # 常驻配置（Spring Boot 外部配置，覆盖 jar 内配置）
├── jeeagile-demo-web-3.0.0.jar        # 后端 jar（cwd=/jeeagile 启动）
├── start.sh                           # 原 Java 启动脚本（kill 旧进程 + nohup java）
├── nohup.out                          # Java 标准输出
├── jeeagile-demo/                     # 前端 vue3 静态文件（nginx root）
├── jeeagile-ai/                       # Python AI 服务
│   ├── .env                           # 常驻配置（pydantic-settings 读取）
│   ├── .venv/                         # Python 3.12 虚拟环境（不入库不覆盖）
│   ├── app/  config/  requirements.txt  run.sh
│   └── logs/stdout.log                # uvicorn 标准输出
└── backup/<时间戳>/                    # 每次部署自动备份
```

## 服务与端口

| 服务 | 监听 | 启动方式 | 日志 |
|---|---|---|---|
| Java (jeeagile-demo-web) | 0.0.0.0:9901（prod 无 context-path） | cwd=/jeeagile：`nohup java -Xms256m -Xmx512m -XX:MaxNewSize=64m -jar jeeagile-demo-web-3.0.0.jar --application.log.home=/data/log --spring.profiles.active=prod` | `/jeeagile/nohup.out`、`/data/log(s)/jeeagile/demo.log` |
| Python AI（jeeagile-ai-python） | 127.0.0.1:8100 | `cd /jeeagile/jeeagile-ai && ./run.sh`（uvicorn 单 worker） | `logs/stdout.log` |
| nginx | 6688 | systemctl | `/var/log/nginx/` |

端口实测（首次部署时）：6688 nginx、9901 java、8100 uvicorn（仅本机）。

## nginx 关键配置（/etc/nginx/nginx.conf 的 6688 server 块）

- `listen 6688 default_server; root /jeeagile/jeeagile-demo;`
- `underscores_in_headers on;` —— 必须！否则请求头 `AGILE_TOKEN` 会被丢弃导致 401
- `client_max_body_size 60m;`（与 Java multipart 50MB/60MB 对齐）
- `location /` → `try_files $uri $uri/ /index.html;`（SPA history 路由）
- `location ^~ /prod-api/ai/internal/ { return 404; }` —— 内部接口对外兜底屏蔽
- `location /prod-api/ { proxy_pass http://127.0.0.1:9901/; }`（X-Real-IP / X-Forwarded-For 透传）
- `location /prod-ai-api/ { proxy_pass http://127.0.0.1:8100/api/v1/; ... SSE 配置 }`
  - SSE 必需：`proxy_http_version 1.1; proxy_set_header Connection ""; proxy_buffering off; proxy_cache off; gzip off; proxy_read_timeout 900s; proxy_send_timeout 900s;`

## 常驻配置要点（内容以服务器文件为准，部署脚本不覆盖）

**/jeeagile/application-prod.properties**
- MySQL：`127.0.0.1:3306/agile`（mysql / Mysql@2021），`spring.cache.type=jcache`，`agile.upload-path=/data/upload`，`agile.demo-enabled=true`
- AI 段（必须存在，否则 AgileAiProperties @PostConstruct 启动失败）：
  - `agile.ai.crypto-secret` / `agile.ai.internal-token`（与 Python .env 的 `AI_CRYPTO_SECRET` / `AI_INTERNAL_TOKEN` 必须完全一致）
  - `agile.ai.internal-action-enabled=true`、`agile.security.anon-url=/ai/internal/**`
  - `spring.servlet.multipart.max-file-size=50MB` / `max-request-size=60MB`

**/jeeagile/jeeagile-ai/.env**（全部 127.0.0.1）
- `AGILE_MYSQL_URL=mysql+aiomysql://mysql:Mysql%402021@127.0.0.1:3306/agile?charset=utf8mb4`
- `AGILE_PGVECTOR_URL=postgresql+asyncpg://postgres:Rds%23Edu%232026@127.0.0.1:54132/jeeagile_ai`（密码 Rds#Edu#2026，URL 编码）
- `AI_JAVA_BASE_URL=http://127.0.0.1:9901`、`AI_HOST=127.0.0.1`、`AI_PORT=8100`
- `AI_DEMO_ENABLED=true`（与 Java `agile.demo-enabled=true` 同步）
- `AI_CORS_ORIGINS=http://demo.jeeagile.vip`

## 数据库

- MySQL 8（宿主机 127.0.0.1:3306）：库 `agile`，17 张 `agile_ai_*` 表 + AI 菜单/字典已存在（`sql/agile/mysql/06-agile-ai.sql` 已执行，**勿重导，开头会 DROP 表**）
- PostgreSQL（Docker 容器 pgsd-postgres，pgvector/pgvector:pg16，宿主 127.0.0.1:54132）：库 `jeeagile_ai`，已执行 `CREATE EXTENSION IF NOT EXISTS vector`
- 上传目录 `/data/upload` 已存在

## Python 环境（一次性初始化已完成，重建时参考）

1. 卸载系统 python3.6.8（yum remove 7 个 python3-* 包 + 清理 /usr/local/lib/python3.6 与 /usr/local/bin 下 cloud-init 残留；`/usr/bin/python` 为 python2.7 是 yum 依赖，勿动）
   - 副作用：cloud-init（原 pip 安装在 3.6 上）已随卸载失效
2. Miniconda：**新版（26.x）要求 GLIBC ≥ 2.28 装不上**，用 `Miniconda3-py312_24.11.1-0-Linux-x86_64.sh`（清华镜像 https://mirrors.tuna.tsinghua.edu.cn/anaconda/miniconda/）静默安装到 `/opt/miniconda3`，软链 `python3`/`python3.12`/`pip3` 到 `/usr/local/bin/`
3. venv：`cd /jeeagile/jeeagile-ai && python3 -m venv .venv`
4. 依赖安装（阿里云 pypi 镜像）：先固定 `numpy==1.26.4`、`greenlet==3.1.1`（新版本只提供 manylinux_2_28 wheel，glibc 2.17 下会退回源码编译并失败），再 `pip install -r requirements.txt`
   - 已装关键版本：fastapi 0.115.0 / uvicorn 0.32.0 / pydantic 2.11.7 / sqlalchemy 2.0.59 / asyncpg 0.30.0 / aiomysql 0.2.0 / pgvector 0.3.0 / mcp 1.30.0 / cryptography 43.0.1
5. 没有使用 Docker（Dockerfile 仍留在目录中但未启用）

## 回滚示例

```bash
# 在服务器上，BACKUP=/jeeagile/backup/<时间戳>
mv /jeeagile/backup/<时间戳>/jeeagile-demo-web-3.0.0.jar /jeeagile/   # 恢复旧 jar 后重启 Java
mv /jeeagile/jeeagile-demo /tmp/frontend-bad && mv /jeeagile/backup/<时间戳>/frontend-old /jeeagile/jeeagile-demo
tar xzf /jeeagile/backup/<时间戳>/ai-app-old.tar.gz -C /jeeagile/jeeagile-ai   # 恢复 AI 代码后重启 uvicorn
```

## 故障排查

| 现象 | 排查方向 |
|---|---|
| 后端 502/无法访问 | `tail -100 /jeeagile/nohup.out`；常见为 application-prod.properties 缺 agile.ai.* 导致启动失败 |
| 经 nginx 访问接口 401 | nginx 是否保留 `underscores_in_headers on`（AGILE_TOKEN 被丢） |
| AI 502 | `tail -100 /jeeagile/jeeagile-ai/logs/stdout.log`；或 `curl 127.0.0.1:8100/readyz` 看 mysql/postgres/pgvector 哪项 false |
| readyz 502 但服务在跑 | 检查 /prod-ai-api/ 反代路径（8100 的 /api/v1/ 前缀）与 SSE 头 |
| curl演示域名拿到 frameset | 那是阿里云 URL 转发页，改用 www.jeeagile.vip:6688 |
