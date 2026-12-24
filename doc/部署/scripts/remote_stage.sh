#!/usr/bin/env bash
# 远端部署阶段脚本（由 deploy.sh 上传到服务器 /tmp/remote_stage.sh 后以 root 执行）
# 执行前 /tmp 下应存在对应文件：
#   backend:  /tmp/jeeagile-demo-web-3.0.0.jar.new
#   frontend: /tmp/jeeagile-demo-frontend-dist.tar.gz
#   ai:       /tmp/jeeagile-ai-python-code.tar.gz
# 用法: bash /tmp/remote_stage.sh [backend] [frontend] [ai]
# 注意: 不覆盖常驻配置 /jeeagile/application-prod.properties 与 /jeeagile/jeeagile-ai/.env
set -euo pipefail

BACKUP="/jeeagile/backup/$(date +%Y%m%d%H%M%S)"
mkdir -p "$BACKUP"
MODE=" $* "
has() { case "$MODE" in *" $1 "*) return 0 ;; *) return 1 ;; esac; }

if has backend; then
  echo "[remote] backend: 替换 jar 并重启 Java"
  cd /jeeagile
  if [ -f jeeagile-demo-web-3.0.0.jar ]; then mv jeeagile-demo-web-3.0.0.jar "$BACKUP/"; fi
  mv -f /tmp/jeeagile-demo-web-3.0.0.jar.new jeeagile-demo-web-3.0.0.jar
  pkill -9 -f 'jeeagile-demo-web-3.0.0.jar' || true
  sleep 2
  setsid nohup java -Xms256m -Xmx512m -XX:MaxNewSize=64m -jar jeeagile-demo-web-3.0.0.jar \
    --application.log.home=/data/log --spring.profiles.active=prod > nohup.out 2>&1 < /dev/null &
  echo "[remote] backend: Java 已启动"
fi

if has frontend; then
  echo "[remote] frontend: 替换 /jeeagile/jeeagile-demo"
  if [ -d /jeeagile/jeeagile-demo ] && [ "$(ls -A /jeeagile/jeeagile-demo)" ]; then
    mv /jeeagile/jeeagile-demo "$BACKUP/frontend-old"
  fi
  mkdir -p /jeeagile/jeeagile-demo
  tar xzf /tmp/jeeagile-demo-frontend-dist.tar.gz -C /jeeagile/jeeagile-demo
  find /jeeagile/jeeagile-demo -name '._*' -delete
  echo "[remote] frontend: 已替换（顶层 $(ls /jeeagile/jeeagile-demo | wc -l) 项）"
fi

if has ai; then
  echo "[remote] ai: 更新 /jeeagile/jeeagile-ai 并重启 uvicorn"
  cd /jeeagile/jeeagile-ai
  if [ -d app ]; then tar czf "$BACKUP/ai-app-old.tar.gz" app; fi
  tar xzf /tmp/jeeagile-ai-python-code.tar.gz
  find app -name '__pycache__' -type d -exec rm -rf {} + 2>/dev/null || true
  pkill -f 'jeeagile-ai/.venv/bin/uvicorn' || true
  sleep 1
  setsid nohup ./run.sh > logs/stdout.log 2>&1 < /dev/null &
  echo "[remote] ai: uvicorn 已启动"
fi

echo "[remote] DEPLOY_STAGE_OK mode=[$*] backup=$BACKUP"
