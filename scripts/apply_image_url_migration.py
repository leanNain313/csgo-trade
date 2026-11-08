#!/usr/bin/env python3
# -*- coding: utf-8 -*-
import os
import paramiko
from pathlib import Path

HOST = "175.24.138.204"
USER = "root"
PASSWORD = os.environ["SSH_PASSWORD"]
DB_USER = os.environ.get("DB_USERNAME", "root")
DB_PASS = os.environ["DB_PASSWORD"]
DB_NAME = os.environ.get("DB_NAME", "csgo_trading")
SQL_FILE = Path(__file__).resolve().parent.parent / "backend/src/main/resources/sql/add_market_item_image_url.sql"

client = paramiko.SSHClient()
client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
client.connect(HOST, port=22, username=USER, password=PASSWORD, timeout=15)

sftp = client.open_sftp()
remote = "/tmp/add_market_item_image_url.sql"
sftp.put(str(SQL_FILE), remote)
sftp.close()

cmd = f"docker exec -i mysql-mysql-1 mysql -u'{DB_USER}' -p'{DB_PASS}' '{DB_NAME}' < {remote} 2>&1"
stdin, stdout, stderr = client.exec_command(cmd, timeout=60)
print(stdout.read().decode("utf-8", errors="replace"))
err = stderr.read().decode("utf-8", errors="replace")
if err.strip():
    print("STDERR:", err)

verify_cmd = (
    f"docker exec mysql-mysql-1 mysql -u'{DB_USER}' -p'{DB_PASS}' -e "
    f"\"SHOW COLUMNS FROM {DB_NAME}.market_item LIKE 'image_url';\" 2>&1"
)
stdin, stdout, stderr = client.exec_command(verify_cmd, timeout=30)
print("=== verify image_url column ===")
print(stdout.read().decode("utf-8", errors="replace"))

client.exec_command(f"rm -f {remote}")
client.close()
print("远程数据库结构更新完成")
