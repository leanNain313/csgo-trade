#!/usr/bin/env bash
# Ubuntu/Debian：国内源安装 Playwright + Chromium（CSQAQ 抓取脚本）
set -eu
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

export PIP_INDEX_URL="${PIP_INDEX_URL:-https://pypi.tuna.tsinghua.edu.cn/simple}"
export PLAYWRIGHT_DOWNLOAD_HOST="${PLAYWRIGHT_DOWNLOAD_HOST:-https://cdn.npmmirror.com/binaries/playwright}"
export PLAYWRIGHT_CHROMIUM_DOWNLOAD_HOST="${PLAYWRIGHT_CHROMIUM_DOWNLOAD_HOST:-$PLAYWRIGHT_DOWNLOAD_HOST}"

python3 -m pip install --upgrade pip -i "$PIP_INDEX_URL"
python3 -m pip install -r requirements-csqaq-playwright.txt -i "$PIP_INDEX_URL"
python3 -m playwright install --with-deps chromium

echo ""
echo "验证安装:"
python3 -m playwright --version
python3 -c "
import json, subprocess
out = subprocess.check_output(
    ['python3', 'fetch_csqaq_playwright.py', 'chart-all', '--good-id', '58'],
    text=True,
)
data = json.loads(out)
n = len(data.get('data') or [])
print(f'chart-all 测试: code={data.get(\"code\")} K线条数={n}')
"
echo "完成。目录: $SCRIPT_DIR"
