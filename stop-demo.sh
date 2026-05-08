#!/bin/zsh

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
OUT_DIR="$ROOT_DIR/out"
BACKEND_PID_FILE="$OUT_DIR/backend.pid"
FRONTEND_PID_FILE="$OUT_DIR/frontend.pid"

stop_pid_file() {
  local pid_file="$1"
  local name="$2"

  if [[ ! -f "$pid_file" ]]; then
    echo "${name} 未发现 PID 文件"
    return 0
  fi

  local pid
  pid="$(cat "$pid_file" 2>/dev/null || true)"
  if [[ -z "${pid:-}" ]]; then
    rm -f "$pid_file"
    echo "${name} PID 文件为空，已清理"
    return 0
  fi

  if kill -0 "$pid" 2>/dev/null; then
    echo "停止 ${name}，PID=$pid"
    kill "$pid" 2>/dev/null || true
    sleep 2
    if kill -0 "$pid" 2>/dev/null; then
      kill -9 "$pid" 2>/dev/null || true
    fi
  else
    echo "${name} 进程已不存在"
  fi

  rm -f "$pid_file"
}

stop_pid_file "$BACKEND_PID_FILE" "后端服务"
stop_pid_file "$FRONTEND_PID_FILE" "前端服务"

echo "已完成停止。"
