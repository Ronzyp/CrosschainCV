#!/bin/zsh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
OUT_DIR="$ROOT_DIR/out"
BACKEND_DIR="$ROOT_DIR/backend"
FRONTEND_DIR="$ROOT_DIR/frontend"

BACKEND_PORT="${SERVER_PORT:-18081}"
FRONTEND_PORT="${FRONTEND_PORT:-5173}"
DB_HOST="${RELAYER_DB_HOST:-127.0.0.1}"
DB_PORT="${RELAYER_DB_PORT:-3306}"
DB_NAME="${RELAYER_DB_NAME:-relayer}"
DB_USER="${RELAYER_DB_USER:-root}"
DB_PASSWORD="${RELAYER_DB_PASSWORD:-root1234}"

BACKEND_LOG="$OUT_DIR/backend.log"
FRONTEND_LOG="$OUT_DIR/frontend.log"
BACKEND_PID_FILE="$OUT_DIR/backend.pid"
FRONTEND_PID_FILE="$OUT_DIR/frontend.pid"

mkdir -p "$OUT_DIR"

stop_pid_file() {
  local pid_file="$1"
  if [[ -f "$pid_file" ]]; then
    local pid
    pid="$(cat "$pid_file" 2>/dev/null || true)"
    if [[ -n "${pid:-}" ]] && kill -0 "$pid" 2>/dev/null; then
      echo "停止旧进程 PID=$pid"
      kill "$pid" 2>/dev/null || true
      sleep 2
      if kill -0 "$pid" 2>/dev/null; then
        kill -9 "$pid" 2>/dev/null || true
      fi
    fi
    rm -f "$pid_file"
  fi
}

wait_for_port() {
  local host="$1"
  local port="$2"
  local name="$3"
  local retries="${4:-30}"

  for ((i=1; i<=retries; i++)); do
    if curl -s "http://${host}:${port}" >/dev/null 2>&1; then
      echo "${name} 已启动：http://${host}:${port}"
      return 0
    fi
    sleep 1
  done

  echo "${name} 启动超时，请查看日志："
  return 1
}

echo ">>> 准备启动多链互联中继系统前后端"

stop_pid_file "$BACKEND_PID_FILE"
stop_pid_file "$FRONTEND_PID_FILE"

if [[ ! -f "$BACKEND_DIR/target/relayer-demo-backend-0.0.1-SNAPSHOT.jar" ]]; then
  echo ">>> 后端 Jar 不存在，开始构建"
  (cd "$BACKEND_DIR" && mvn -q -DskipTests package)
fi

if [[ ! -d "$FRONTEND_DIR/node_modules" ]]; then
  echo ">>> 前端依赖不存在，开始安装"
  (cd "$FRONTEND_DIR" && npm install)
fi

echo ">>> 启动后端"
(
  cd "$BACKEND_DIR"
  export SERVER_PORT="$BACKEND_PORT"
  export RELAYER_DB_HOST="$DB_HOST"
  export RELAYER_DB_PORT="$DB_PORT"
  export RELAYER_DB_NAME="$DB_NAME"
  export RELAYER_DB_USER="$DB_USER"
  export RELAYER_DB_PASSWORD="$DB_PASSWORD"
  nohup java -jar target/relayer-demo-backend-0.0.1-SNAPSHOT.jar > "$BACKEND_LOG" 2>&1 &
  echo $! > "$BACKEND_PID_FILE"
)

echo ">>> 启动前端"
(
  cd "$FRONTEND_DIR"
  nohup npm run dev:live -- --host 127.0.0.1 --port "$FRONTEND_PORT" > "$FRONTEND_LOG" 2>&1 &
  echo $! > "$FRONTEND_PID_FILE"
)

wait_for_port "127.0.0.1" "$BACKEND_PORT" "后端服务" || {
  tail -n 40 "$BACKEND_LOG" || true
  exit 1
}

wait_for_port "127.0.0.1" "$FRONTEND_PORT" "前端服务" || {
  tail -n 40 "$FRONTEND_LOG" || true
  exit 1
}

echo ""
echo "启动完成："
echo "前端地址：http://127.0.0.1:${FRONTEND_PORT}"
echo "后端地址：http://127.0.0.1:${BACKEND_PORT}"
echo "前端日志：$FRONTEND_LOG"
echo "后端日志：$BACKEND_LOG"
