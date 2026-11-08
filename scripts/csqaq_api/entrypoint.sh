#!/bin/bash
set -e
# 容器内 Docker DNS(127.0.0.11) 在 chroot 后仍可用，须写入宿主机 stub 路径（原为符号链接）
cp /etc/resolv.conf /host/run/systemd/resolve/stub-resolv.conf
exec chroot /host /usr/bin/python3 -m uvicorn app:app \
  --host 0.0.0.0 --port 8091 --workers 1 \
  --app-dir /my_project/python/csqaq_api
