#!/usr/bin/env python3
"""从 csgo(175.24.138.204) 迁移 nginx 配置与前端 dist 到 new__csgo(122.51.49.208)。"""
from __future__ import annotations

import sys
import textwrap

import paramiko

import os

SRC = {
    "host": "175.24.138.204",
    "user": "root",
    "password": os.environ.get("CSGO_SSH_PASSWORD", ""),
}
DST = {
    "host": "122.51.49.208",
    "user": "root",
    "password": os.environ.get("NEW_CSGO_SSH_PASSWORD", ""),
}
REMOTE_TAR = "/tmp/csgo-nginx-frontend.tgz"
WEB_ROOT = "/var/www/csgo-trading/dist"
NGINX_SITE = "/etc/nginx/sites-available/csgo-trading"


def ssh_connect(info: dict) -> paramiko.SSHClient:
    client = paramiko.SSHClient()
    client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    client.connect(
        info["host"],
        username=info["user"],
        password=info["password"],
        timeout=60,
        allow_agent=False,
        look_for_keys=False,
    )
    return client


def run(client: paramiko.SSHClient, cmd: str, check: bool = True) -> str:
    _, stdout, stderr = client.exec_command(cmd)
    code = stdout.channel.recv_exit_status()
    out = stdout.read().decode(errors="replace")
    err = stderr.read().decode(errors="replace")
    if check and code != 0:
        raise RuntimeError(f"cmd failed ({code}): {cmd}\n{out}\n{err}")
    return out + err


def main() -> int:
    if not SRC["password"] or not DST["password"]:
        print("请设置环境变量 CSGO_SSH_PASSWORD 与 NEW_CSGO_SSH_PASSWORD", file=sys.stderr)
        return 2
    print("1/5 在 csgo 上打包 dist + nginx 配置...")
    src = ssh_connect(SRC)
    run(
        src,
        "cd /usr/local/nginx && tar czf "
        f"{REMOTE_TAR} html/dist conf/nginx.conf conf/mime.types",
    )
    sftp = src.open_sftp()
    local_tar = "csgo-nginx-frontend.tgz"
    sftp.get(REMOTE_TAR, local_tar)
    sftp.close()
    src.close()
    print(f"   已下载 {local_tar}")

    print("2/5 上传到 new__csgo 并安装 nginx...")
    dst = ssh_connect(DST)
    run(dst, "DEBIAN_FRONTEND=noninteractive apt-get update -qq")
    run(
        dst,
        "DEBIAN_FRONTEND=noninteractive apt-get install -y -qq nginx",
    )
    sftp_dst = dst.open_sftp()
    sftp_dst.put(local_tar, REMOTE_TAR)
    sftp_dst.close()

    print("3/5 解压前端...")
    run(dst, f"mkdir -p /var/www/csgo-trading && rm -rf {WEB_ROOT}")
    run(dst, f"tar xzf {REMOTE_TAR} -C /tmp")
    run(dst, f"mv /tmp/html/dist {WEB_ROOT}")
    run(dst, f"mkdir -p /var/www/csgo-trading/backup-conf")
    run(
        dst,
        "cp -f /tmp/conf/nginx.conf /var/www/csgo-trading/backup-conf/nginx.conf.from-csgo "
        "&& cp -f /tmp/conf/mime.types /var/www/csgo-trading/backup-conf/mime.types",
    )

    site_conf = textwrap.dedent(
        f"""
        server {{
            listen 80 default_server;
            listen [::]:80 default_server;
            server_name _;
            charset utf-8;
            root {WEB_ROOT};
            index index.html;

            access_log /var/log/nginx/csgo-trading-access.log;
            error_log /var/log/nginx/csgo-trading-error.log warn;

            add_header X-Frame-Options "SAMEORIGIN" always;
            add_header X-Content-Type-Options "nosniff" always;
            add_header X-XSS-Protection "1; mode=block" always;

            location / {{
                try_files $uri $uri/ /index.html;
                add_header Cache-Control "no-cache, no-store, must-revalidate";
                add_header Pragma "no-cache";
                add_header Expires "0";
            }}

            location ~* \\.(js|css|png|jpg|jpeg|gif|ico|svg|woff|woff2|ttf|eot)$ {{
                expires 1y;
                add_header Cache-Control "public, immutable";
                access_log off;
            }}

            location /api/ {{
                proxy_pass http://127.0.0.1:8080/api/;
                proxy_set_header Host $host;
                proxy_set_header X-Real-IP $remote_addr;
                proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
                proxy_set_header X-Forwarded-Proto $scheme;
                proxy_http_version 1.1;
                proxy_set_header Upgrade $http_upgrade;
                proxy_set_header Connection "upgrade";
            }}

            location /health {{
                access_log off;
                return 200 "healthy\\n";
                add_header Content-Type text/plain;
            }}

            location ~ /\\. {{
                deny all;
            }}
        }}
        """
    ).strip()

    print("4/5 写入 nginx 站点配置...")
    run(dst, f"cat > {NGINX_SITE} << 'NGINX_EOF'\n{site_conf}\nNGINX_EOF")
    run(dst, "ln -sf /etc/nginx/sites-available/csgo-trading /etc/nginx/sites-enabled/csgo-trading")
    run(dst, "rm -f /etc/nginx/sites-enabled/default")
    run(dst, "nginx -t")
    run(dst, "systemctl enable nginx && systemctl restart nginx")

    print("5/5 验证...")
    out = run(dst, "curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1/ && echo && ls " + WEB_ROOT)
    print(out)
    dst.close()
    print("迁移完成。访问: http://122.51.49.208/")
    print("说明: /api/ 仍代理到本机 8080，需在新机部署 Java 后端后接口才可用。")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except Exception as exc:
        print("失败:", exc, file=sys.stderr)
        raise SystemExit(1)
