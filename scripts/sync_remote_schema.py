#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""同步数据库结构到远程服务器"""

import os
import paramiko
from pathlib import Path

HOST = "175.24.138.204"
USER = "root"
PASSWORD = os.environ["SSH_PASSWORD"]
DB_USER = os.environ.get("DB_USERNAME", "root")
DB_PASS = os.environ["DB_PASSWORD"]
DB_NAME = os.environ.get("DB_NAME", "csgo_trading")

SQL_FILE = Path(__file__).resolve().parent.parent / "backend/src/main/resources/sql/sync_schema_comments.sql"

client = paramiko.SSHClient()
client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
client.connect(HOST, port=22, username=USER, password=PASSWORD, timeout=15)

# 上传 SQL 到服务器临时目录
sftp = client.open_sftp()
remote_path = "/tmp/sync_schema_comments.sql"
sftp.put(str(SQL_FILE), remote_path)
sftp.close()
print(f"Uploaded: {remote_path}")

# 执行 SQL
cmd = f"docker exec -i mysql-mysql-1 mysql -u'{DB_USER}' -p'{DB_PASS}' '{DB_NAME}' < {remote_path} 2>&1"
stdin, stdout, stderr = client.exec_command(cmd, timeout=120)
out = stdout.read().decode("utf-8", errors="replace")
err = stderr.read().decode("utf-8", errors="replace")
if out.strip():
    print(out)
if err.strip():
    print("STDERR:", err)

# 验证表注释
verify_cmd = f"""docker exec mysql-mysql-1 mysql -u'{DB_USER}' -p'{DB_PASS}' -N -e "
SELECT TABLE_NAME, TABLE_COMMENT FROM information_schema.TABLES
WHERE TABLE_SCHEMA='csgo_trading' ORDER BY TABLE_NAME;
" 2>&1"""
stdin, stdout, stderr = client.exec_command(verify_cmd, timeout=30)
print("\n=== 表注释 ===")
print(stdout.read().decode("utf-8", errors="replace"))

# 验证 market_item 字段注释
col_cmd = f"""docker exec mysql-mysql-1 mysql -u'{DB_USER}' -p'{DB_PASS}' -e "
SELECT COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='csgo_trading' AND TABLE_NAME='market_item' ORDER BY ORDINAL_POSITION;
" 2>&1"""
stdin, stdout, stderr = client.exec_command(col_cmd, timeout=30)
print("=== market_item 字段注释 ===")
print(stdout.read().decode("utf-8", errors="replace"))

# 验证 item 新字段
item_cmd = f"""docker exec mysql-mysql-1 mysql -u'{DB_USER}' -p'{DB_PASS}' -e "
SHOW COLUMNS FROM csgo_trading.item WHERE Field IN ('good_id','market_hash_name','category_l2_id');
" 2>&1"""
stdin, stdout, stderr = client.exec_command(item_cmd, timeout=30)
print("=== item 扩展字段 ===")
print(stdout.read().decode("utf-8", errors="replace"))

client.exec_command(f"rm -f {remote_path}")
client.close()
print("同步完成")
