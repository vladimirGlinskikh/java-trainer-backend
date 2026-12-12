#!/usr/bin/env bash
# Собирает фронтенд и запускает его отдельно от API.
# Каталог решений должен совпадать с путём на хосте: демон Docker монтирует его в песочницу по этому пути.
set -euo pipefail

tmp=/var/lib/java-trainer/tmp
mkdir -p "$tmp" /var/lib/java-trainer/data

if ! grep -q " ${tmp} " /proc/mounts; then
  echo "Каталог ${tmp} не смонтирован с хоста тем же путём. Проверка кода не увидит файлы решения." >&2
fi

backend_pid=""
frontend_pid=""

shutdown() {
  if [[ -n "$frontend_pid" ]]; then
    kill -- -"$frontend_pid" 2>/dev/null || true
  fi
  if [[ -n "$backend_pid" ]]; then
    kill -- -"$backend_pid" 2>/dev/null || true
  fi
  wait 2>/dev/null || true
}

trap 'shutdown; exit 143' TERM
trap 'shutdown; exit 130' INT

echo "Запускаем бэкенд на порту 8080"
setsid java -jar /opt/backend/app.jar &
backend_pid=$!

echo "Собираем фронтенд"
cd /opt/frontend
npm run build

echo "Ждём API"
ready=0
for _ in $(seq 1 60); do
  if curl -fsS --max-time 1 http://127.0.0.1:8080/api/course >/dev/null; then
    ready=1
    break
  fi
  if ! kill -0 "$backend_pid" 2>/dev/null; then
    echo "Бэкенд завершился до готовности API" >&2
    exit 1
  fi
  sleep 1
done
if [ "$ready" -ne 1 ]; then
  echo "API не ответил за 60 секунд" >&2
  exit 1
fi

echo "Запускаем фронтенд на порту 5173"
setsid npm run preview -- --host 0.0.0.0 --port 5173 &
frontend_pid=$!

set +e
wait -n "$backend_pid" "$frontend_pid"
status=$?
set -e
shutdown
exit "$status"
