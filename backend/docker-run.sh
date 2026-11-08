#!/bin/bash
set -e
cd "$(dirname "$0")"

JAR=/my_project/java/item-record/item-trading-2026.10.12.jar
if [ ! -f "$JAR" ]; then
  echo "jar 不存在: $JAR"
  exit 1
fi
mkdir -p /my_project/java/item-record/logs
docker network create item-record-net 2>/dev/null || true

docker build -t item-record:latest .

if docker ps -a --format '{{.Names}}' | grep -qx 'item-record'; then
  docker rm -f item-record
fi

docker create \
  --name item-record \
  --restart unless-stopped \
  --network item-record-net \
  -p 8080:8080 \
  -v /my_project/jdk/jdk-17.0.8:/my_project/jdk/jdk-17.0.8:ro \
  -v /my_project/java/item-record/item-trading-2026.10.12.jar:/app/item-trading-2026.10.12.jar:ro \
  -v /my_project/java/item-record/logs:/app/logs \
  -e TZ=Asia/Shanghai \
  -e JAVA_TOOL_OPTIONS="-Duser.timezone=Asia/Shanghai -Dfile.encoding=UTF-8" \
  -e CSQAQ_CRAWL_BASE_URL=http://csqaq-api:8091 \
  item-record:latest

docker start item-record
