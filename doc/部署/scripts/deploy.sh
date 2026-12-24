#!/usr/bin/env bash
# JeeAgile 一键部署脚本（在本地仓库执行，macOS 自带 expect 输入密码）
#
# 用法：
#   bash "doc/部署/scripts/deploy.sh"                  # 全量：后端 + 前端 + AI
#   bash "doc/部署/scripts/deploy.sh" --backend        # 仅后端（mvn 构建 → 上传 → 重启 Java 9901）
#   bash "doc/部署/scripts/deploy.sh" --frontend       # 仅前端（vite 构建 → 上传 → 替换 dist）
#   bash "doc/部署/scripts/deploy.sh" --ai             # 仅 AI（打包 jeeagile-ai-python → 重启 uvicorn 8100）
#   bash "doc/部署/scripts/deploy.sh" --frontend --ai  # 可组合多个开关
#
# 环境变量：
#   DEPLOY_HOST  服务器地址（默认 121.196.157.216）
#   DEPLOY_PASS  root 密码（默认 JeeAgile@2021）
#
# 说明：
#   - 配置文件 /jeeagile/application-prod.properties、/jeeagile/jeeagile-ai/.env 常驻服务器，本脚本不覆盖
#   - 每次部署旧产物备份在服务器 /jeeagile/backup/<时间戳>/
#   - 沙箱中运行 expect 会报 "no more ptys"，需要在沙箱外（或用户终端）执行
set -euo pipefail

SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)
REPO_ROOT=$(cd "$SCRIPT_DIR/../../.." && pwd)
export DEPLOY_HOST="${DEPLOY_HOST:-121.196.157.216}"
export DEPLOY_PASS="${DEPLOY_PASS:-JeeAgile@2021}"
BASE_URL="http://www.jeeagile.vip:6688"

DO_BACKEND=0 DO_FRONTEND=0 DO_AI=0
for arg in "$@"; do
  case "$arg" in
    --backend)  DO_BACKEND=1 ;;
    --frontend) DO_FRONTEND=1 ;;
    --ai)       DO_AI=1 ;;
    -h|--help)  sed -n '2,20p' "$0"; exit 0 ;;
    *) echo "未知参数: $arg（可用: --backend --frontend --ai）" >&2; exit 1 ;;
  esac
done
if [ $((DO_BACKEND + DO_FRONTEND + DO_AI)) -eq 0 ]; then
  DO_BACKEND=1; DO_FRONTEND=1; DO_AI=1
fi

log()  { printf '\n==== %s ====\n' "$*"; }
fail() { echo "[FAIL] $*" >&2; exit 1; }

TMP=$(mktemp -d /tmp/jeeagile-deploy.XXXXXX)
trap 'rm -rf "$TMP"' EXIT
SCP_FILES=()

# ---------- 1. 本地构建 ----------
if [ "$DO_BACKEND" = 1 ]; then
  log "构建后端 jar（mvn package，-DskipTests）"
  ( cd "$REPO_ROOT" && mvn -pl jeeagile-module/jeeagile-demo/jeeagile-demo-web -am clean package -DskipTests )
  JAR="$REPO_ROOT/jeeagile-module/jeeagile-demo/jeeagile-demo-web/target/jeeagile-demo-web-3.0.0.jar"
  [ -f "$JAR" ] || fail "未找到构建产物 $JAR"
  cp "$JAR" "$TMP/jeeagile-demo-web-3.0.0.jar.new"
  SCP_FILES+=("$TMP/jeeagile-demo-web-3.0.0.jar.new")
fi

if [ "$DO_FRONTEND" = 1 ]; then
  log "构建前端 dist（npm run build:prod）"
  ( cd "$REPO_ROOT/jeeagile-vue3-ui" && npm run build:prod )
  [ -f "$REPO_ROOT/jeeagile-vue3-ui/dist/index.html" ] || fail "未找到前端构建产物 dist/index.html"
  ( cd "$REPO_ROOT/jeeagile-vue3-ui/dist" && COPYFILE_DISABLE=1 tar --no-xattrs -czf "$TMP/jeeagile-demo-frontend-dist.tar.gz" . )
  SCP_FILES+=("$TMP/jeeagile-demo-frontend-dist.tar.gz")
fi

if [ "$DO_AI" = 1 ]; then
  log "打包 AI Python 代码（排除 .venv/.env/logs/tests）"
  ( cd "$REPO_ROOT/jeeagile-ai-python" && COPYFILE_DISABLE=1 tar --no-xattrs -czf "$TMP/jeeagile-ai-python-code.tar.gz" \
      --exclude='__pycache__' --exclude='*.pyc' app config requirements.txt run.sh )
  SCP_FILES+=("$TMP/jeeagile-ai-python-code.tar.gz")
fi

# ---------- 2. 上传 ----------
log "上传部署包到 $DEPLOY_HOST:/tmp"
"$SCRIPT_DIR/scp.exp" "scp -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null ${SCP_FILES[*]} $SCRIPT_DIR/remote_stage.sh root@$DEPLOY_HOST:/tmp/"

# ---------- 3. 远端替换并重启 ----------
STAGE_ARGS=""
[ "$DO_BACKEND" = 1 ] && STAGE_ARGS="$STAGE_ARGS backend"
[ "$DO_FRONTEND" = 1 ] && STAGE_ARGS="$STAGE_ARGS frontend"
[ "$DO_AI" = 1 ] && STAGE_ARGS="$STAGE_ARGS ai"
log "远端执行：bash /tmp/remote_stage.sh$STAGE_ARGS"
"$SCRIPT_DIR/ssh.exp" "bash /tmp/remote_stage.sh$STAGE_ARGS"

# ---------- 4. 验证（外网经 nginx 6688） ----------
wait_ok() {  # <描述> <GET|POST> <url> <期望码> <超时秒>
  local desc=$1 method=$2 url=$3 expect=${4:-200} timeout=${5:-120} code i=0
  while [ "$i" -lt "$timeout" ]; do
    code=$(curl -s -o /dev/null -m 10 -w '%{http_code}' -X "$method" "$url" || true)
    if [ "$code" = "$expect" ]; then echo "[OK] $desc -> HTTP $code"; return 0; fi
    sleep 3; i=$((i + 3))
  done
  echo "[FAIL] $desc -> 最后状态码 $code  ($url)" >&2
  return 1
}

VERIFY_FAIL=0
if [ "$DO_BACKEND" = 1 ]; then
  log "验证 Java 后端（启动约 30-60 秒，最长等待 150 秒）"
  wait_ok "POST /prod-api/system/kaptcha/image" POST "$BASE_URL/prod-api/system/kaptcha/image" 200 150 || VERIFY_FAIL=1
fi
if [ "$DO_FRONTEND" = 1 ]; then
  log "验证前端页面"
  wait_ok "GET /" GET "$BASE_URL/" 200 30 || VERIFY_FAIL=1
fi
if [ "$DO_AI" = 1 ]; then
  log "验证 AI 服务 /readyz（mysql/postgres/pgvector 三项）"
  wait_ok "GET /prod-ai-api/readyz" GET "$BASE_URL/prod-ai-api/readyz" 200 60 || VERIFY_FAIL=1
fi

[ "$VERIFY_FAIL" = 0 ] || fail "验证未通过，查看服务器日志：/jeeagile/nohup.out、/jeeagile/jeeagile-ai/logs/stdout.log"
echo
echo "部署完成：$BASE_URL"
