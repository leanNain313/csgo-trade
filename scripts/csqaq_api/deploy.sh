#!/usr/bin/env bash
# csqaq_api 一键部署：构建镜像、创建并启动容器，等待 /health 就绪。
if grep -q $'\r' "$0" 2>/dev/null; then
  sed -i 's/\r$//' "$0"
  exec bash "$0" "$@"
fi
set -euo pipefail

DEPLOY_DIR="/my_project/python/csqaq_api"
CONTAINER_NAME="csqaq-api"
PORT=8091
HEALTH_URL="http://127.0.0.1:${PORT}/health"
WAIT_SECS=90

log() { echo "[deploy] $*"; }
die() { echo "[deploy] ERROR: $*" >&2; exit 1; }

if [[ "$(id -u)" -ne 0 ]]; then
  die "请使用 root 运行（当前用户 $(whoami)）"
fi

command -v docker >/dev/null || die "未安装 docker"
if docker compose version >/dev/null 2>&1; then
  COMPOSE=(docker compose)
elif command -v docker-compose >/dev/null; then
  COMPOSE=(docker-compose)
else
  die "未找到 docker compose / docker-compose"
fi

[[ -f "${DEPLOY_DIR}/Dockerfile" ]] || die "缺少 ${DEPLOY_DIR}/Dockerfile"
[[ -f "${DEPLOY_DIR}/docker-compose.yml" ]] || die "缺少 ${DEPLOY_DIR}/docker-compose.yml"
[[ -f "${DEPLOY_DIR}/app.py" ]] || die "缺少 ${DEPLOY_DIR}/app.py"

if [[ ! -d /root/.cache/ms-playwright ]]; then
  log "WARN: /root/.cache/ms-playwright 不存在，Playwright 可能无法启动浏览器"
fi

cd "${DEPLOY_DIR}"

log "确保 Docker 网络 item-record-net 存在"
docker network create item-record-net 2>/dev/null || true
touch "${DEPLOY_DIR}/runtime-resolv.conf"

log "停止宿主机上的旧 uvicorn（若有）"
pkill -f 'uvicorn app:app' 2>/dev/null || true
sleep 1

log "停止并移除旧容器"
"${COMPOSE[@]}" down --remove-orphans 2>/dev/null || true
docker rm -f "${CONTAINER_NAME}" 2>/dev/null || true

log "构建镜像（本机 docker，不拉取远端基础镜像）"
docker buildx use default >/dev/null 2>&1 || true
docker build --pull=false -t csqaq-api:local -f Dockerfile .

log "启动容器"
"${COMPOSE[@]}" up -d

log "等待健康检查（最多 ${WAIT_SECS}s）"
for i in $(seq 1 "${WAIT_SECS}"); do
  if curl -sf --max-time 3 "${HEALTH_URL}" >/dev/null 2>&1; then
    log "服务就绪（${i}s）"
    curl -s "${HEALTH_URL}" || true
    echo
    docker ps --filter "name=${CONTAINER_NAME}" --format 'table {{.Names}}\t{{.Status}}\t{{.Ports}}'
    exit 0
  fi
  if ! docker ps --format '{{.Names}}' | grep -qx "${CONTAINER_NAME}"; then
    log "容器未在运行，最近日志："
    docker logs --tail 80 "${CONTAINER_NAME}" 2>&1 || true
    die "容器启动失败"
  fi
  sleep 1
done

log "超时，最近容器日志："
docker logs --tail 80 "${CONTAINER_NAME}" 2>&1 || true
die "健康检查未通过：${HEALTH_URL}"
