# CSQAQ Playwright：Chromium 国内镜像安装（先测速选源，再 install）
# 说明：清华 TUNA 仅镜像 PyPI，不镜像 Playwright 浏览器包；浏览器走 npmmirror（阿里系 CDN）。
# 用法：在 scripts 目录执行  .\install_playwright_chromium.ps1

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

function Test-MirrorUrl {
    param([string]$Url)
    try {
        $req = [System.Net.HttpWebRequest]::Create($Url)
        $req.Method = "HEAD"
        $req.Timeout = 20000
        $resp = $req.GetResponse()
        $len = $resp.Headers["Content-Length"]
        $resp.Close()
        return @{ Ok = $true; Length = $len }
    } catch {
        return @{ Ok = $false; Error = $_.Exception.Message }
    }
}

function Install-WithHost {
    param([string]$Name, [string]$DownloadHost)
    Write-Host "`n=== 使用镜像: $Name ===" -ForegroundColor Cyan
    Write-Host "PLAYWRIGHT_DOWNLOAD_HOST=$DownloadHost"
    $env:PLAYWRIGHT_DOWNLOAD_HOST = $DownloadHost
    $env:PLAYWRIGHT_CHROMIUM_DOWNLOAD_HOST = $DownloadHost
    $env:DEBUG = "pw:install"
    python -m playwright install chromium
    if ($LASTEXITCODE -ne 0) { throw "playwright install 退出码 $LASTEXITCODE" }
}

# 结束可能卡住的安装进程
Get-Process python, node -ErrorAction SilentlyContinue |
    Where-Object { $_.Path -like "*anaconda3*" -and $_.StartTime -lt (Get-Date).AddMinutes(-2) } |
    ForEach-Object {
        Write-Host "结束卡住进程 $($_.ProcessName) $($_.Id)" -ForegroundColor Yellow
        Stop-Process -Id $_.Id -Force -ErrorAction SilentlyContinue
    }

$lock = Join-Path $env:LOCALAPPDATA "ms-playwright\__dirlock"
if (Test-Path $lock) {
    Write-Host "删除残留锁: $lock" -ForegroundColor Yellow
    Remove-Item $lock -Recurse -Force -ErrorAction SilentlyContinue
}

$chromeExe = Join-Path $env:LOCALAPPDATA "ms-playwright\chromium-1223\chrome-win64\chrome.exe"
if (Test-Path $chromeExe) {
    Write-Host "Chromium 已存在: $chromeExe" -ForegroundColor Green
    exit 0
}

# 与当前 Playwright 1.60 对应的 CFT 包（用于测速，不下载完整包）
$probePath = "builds/cft/148.0.7778.96/win64/chrome-win64.zip"

# 顺序：先「清华侧」常配的 PyPI；浏览器镜像无 TUNA，用 npmmirror 两种路径（阿里 CDN）
$mirrors = @(
    @{
        Name = "npmmirror（阿里 CDN，推荐）"
        Host = "https://cdn.npmmirror.com/binaries/playwright"
        Probe = "https://cdn.npmmirror.com/binaries/playwright/$probePath"
    },
    @{
        Name = "npmmirror（registry 路径，阿里备用）"
        Host = "https://registry.npmmirror.com/-/binary/playwright"
        Probe = "https://registry.npmmirror.com/-/binary/playwright/$probePath"
    }
)

Write-Host "pip 可使用清华源（仅 Python 包，与浏览器无关）:" -ForegroundColor DarkGray
Write-Host "  pip install -r requirements-csqaq-playwright.txt -i https://pypi.tuna.tsinghua.edu.cn/simple" -ForegroundColor DarkGray

foreach ($m in $mirrors) {
    Write-Host "`n探测 $($m.Name) ..." -NoNewline
    $t = Test-MirrorUrl -Url $m.Probe
    if (-not $t.Ok) {
        Write-Host " 不可用 ($($t.Error))" -ForegroundColor Red
        continue
    }
    $mb = if ($t.Length) { [math]::Round([int64]$t.Length / 1MB, 1) } else { "?" }
    Write-Host " OK (~${mb} MB)" -ForegroundColor Green
    try {
        Install-WithHost -Name $m.Name -DownloadHost $m.Host
        if (Test-Path $chromeExe) {
            Write-Host "`n安装成功: $chromeExe" -ForegroundColor Green
            exit 0
        }
    } catch {
        Write-Host $_.Exception.Message -ForegroundColor Red
    }
}

Write-Host "`n所有镜像均未完成安装。可检查代理/VPN，或手动设置后重试:" -ForegroundColor Red
Write-Host '  $env:PLAYWRIGHT_DOWNLOAD_HOST="https://cdn.npmmirror.com/binaries/playwright"'
Write-Host "  python -m playwright install chromium"
exit 1
