#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
从 SteamDT 开放平台拉取 CS2 饰品基础信息（/open/cs2/v1/base）。

该接口每天仅可调用一次，脚本会：
  - 默认检测当日是否已成功落盘，避免误重复请求
  - 校验响应后原子写入 JSON（完整响应 + data 数组 + 元信息）
  - 可选将 data 数组导出为 NDJSON 便于逐行恢复

环境变量：
  STEAMDT_API_KEY  — 个人中心申请的 API Key（也可用 --api-key）

示例：
  set STEAMDT_API_KEY=你的key
  python scripts/fetch_steamdt_cs2_base.py

  python scripts/fetch_steamdt_cs2_base.py --force
  python scripts/fetch_steamdt_cs2_base.py --validate-only
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_OUT = ROOT / "scripts" / "data" / "steamdt" / "cs2_base"
API_URL = "https://open.steamdt.com/open/cs2/v1/base"
DEFAULT_TIMEOUT_SEC = 600
MAX_RETRIES = 5
RETRY_BACKOFF_SEC = 3.0


def utc_now_iso() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def local_date_str() -> str:
    return datetime.now().strftime("%Y%m%d")


def sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def atomic_write_bytes(path: Path, content: bytes) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_suffix(path.suffix + ".tmp")
    tmp.write_bytes(content)
    tmp.replace(path)


def atomic_write_json(path: Path, obj: Any, *, indent: int | None = 2) -> None:
    text = json.dumps(obj, ensure_ascii=False, indent=indent)
    atomic_write_bytes(path, text.encode("utf-8"))


def load_json(path: Path) -> Any:
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)


def day_prefix(out_dir: Path, day: str) -> str:
    return f"cs2_base_{day}"


def day_paths(out_dir: Path, day: str) -> dict[str, Path]:
    base = day_prefix(out_dir, day)
    return {
        "raw": out_dir / f"{base}_raw_response.json",
        "items": out_dir / f"{base}_items.json",
        "meta": out_dir / f"{base}_meta.json",
        "ndjson": out_dir / f"{base}_items.ndjson",
        "checksums": out_dir / f"{base}_checksums.txt",
    }


def find_success_meta_for_day(out_dir: Path, day: str) -> Path | None:
    meta = day_paths(out_dir, day)["meta"]
    if not meta.is_file():
        return None
    try:
        m = load_json(meta)
    except (json.JSONDecodeError, OSError):
        return None
    if m.get("fetch_ok") and m.get("item_count", 0) > 0:
        return meta
    return None


def validate_api_payload(payload: dict[str, Any]) -> tuple[list[dict[str, Any]], list[str]]:
    errors: list[str] = []
    if not payload.get("success"):
        errors.append(
            f"success=false, errorCode={payload.get('errorCode')}, "
            f"errorMsg={payload.get('errorMsg')!r}"
        )
        return [], errors
    if payload.get("errorCode") not in (0, None):
        errors.append(f"errorCode 非 0: {payload.get('errorCode')}")
    data = payload.get("data")
    if not isinstance(data, list):
        errors.append(f"data 应为数组，实际为 {type(data).__name__}")
        return [], errors
    if len(data) == 0:
        errors.append("data 为空数组")
        return [], errors
    bad = 0
    for i, row in enumerate(data[:50]):
        if not isinstance(row, dict):
            errors.append(f"data[{i}] 不是对象")
            bad += 1
            continue
        if not row.get("marketHashName"):
            errors.append(f"data[{i}] 缺少 marketHashName")
            bad += 1
    if bad:
        errors.append(f"前 50 条中有 {bad} 条结构异常（仅抽样检查）")
    return data, errors


def fetch_once(api_key: str, timeout_sec: int) -> tuple[bytes, int]:
    req = urllib.request.Request(
        API_URL,
        method="GET",
        headers={
            "Authorization": f"Bearer {api_key}",
            "Accept": "application/json",
            "User-Agent": "item-record-fetch-steamdt/1.0",
        },
    )
    with urllib.request.urlopen(req, timeout=timeout_sec) as resp:
        body = resp.read()
        return body, resp.status


def fetch_with_retries(api_key: str, timeout_sec: int) -> tuple[bytes, int]:
    last_err: Exception | None = None
    for attempt in range(1, MAX_RETRIES + 1):
        try:
            return fetch_once(api_key, timeout_sec)
        except (urllib.error.URLError, urllib.error.HTTPError, TimeoutError) as e:
            last_err = e
            if attempt < MAX_RETRIES:
                wait = RETRY_BACKOFF_SEC * attempt
                print(f"[重试 {attempt}/{MAX_RETRIES}] 请求失败: {e}，{wait:.0f}s 后重试…", file=sys.stderr)
                time.sleep(wait)
    assert last_err is not None
    raise last_err


def write_outputs(
    out_dir: Path,
    day: str,
    raw_body: bytes,
    payload: dict[str, Any],
    items: list[dict[str, Any]],
    http_status: int,
    *,
    write_ndjson: bool,
) -> dict[str, Path]:
    paths = day_paths(out_dir, day)
    atomic_write_bytes(paths["raw"], raw_body)
    atomic_write_json(paths["items"], items, indent=None)
    if write_ndjson:
        lines = [json.dumps(row, ensure_ascii=False) for row in items]
        atomic_write_bytes(paths["ndjson"], ("\n".join(lines) + "\n").encode("utf-8"))
    meta = {
        "api_url": API_URL,
        "fetched_at_utc": utc_now_iso(),
        "local_date": day,
        "http_status": http_status,
        "fetch_ok": True,
        "success": payload.get("success"),
        "errorCode": payload.get("errorCode"),
        "item_count": len(items),
        "raw_bytes": len(raw_body),
        "raw_sha256": sha256_bytes(raw_body),
        "files": {k: p.name for k, p in paths.items() if k != "checksums"},
    }
    atomic_write_json(paths["meta"], meta)
    checksum_lines = []
    for key in ("raw", "items", "meta", "ndjson"):
        p = paths[key]
        if p.is_file():
            checksum_lines.append(f"{sha256_file(p)}  {p.name}")
    atomic_write_bytes(paths["checksums"], ("\n".join(checksum_lines) + "\n").encode("utf-8"))
    latest = out_dir / "latest_meta.json"
    atomic_write_json(latest, {**meta, "meta_file": paths["meta"].name})
    return paths


def validate_saved_day(out_dir: Path, day: str) -> int:
    paths = day_paths(out_dir, day)
    missing = [k for k, p in paths.items() if k != "ndjson" and not p.is_file()]
    if missing:
        print(f"缺少文件: {missing}", file=sys.stderr)
        return 2
    meta = load_json(paths["meta"])
    if not meta.get("fetch_ok"):
        print("meta 标记 fetch_ok=false", file=sys.stderr)
        return 2
    raw = paths["raw"].read_bytes()
    if sha256_bytes(raw) != meta.get("raw_sha256"):
        print("raw 文件 SHA256 与 meta 不一致", file=sys.stderr)
        return 2
    items = load_json(paths["items"])
    if not isinstance(items, list) or len(items) != meta.get("item_count"):
        print("items 条数与 meta.item_count 不一致", file=sys.stderr)
        return 2
    print(
        f"校验通过: day={day}, items={len(items)}, "
        f"raw={paths['raw'].name}, meta={paths['meta'].name}"
    )
    return 0


def parse_args() -> argparse.Namespace:
    p = argparse.ArgumentParser(description="拉取 SteamDT CS2 饰品基础信息并落盘")
    p.add_argument("--api-key", default=os.environ.get("STEAMDT_API_KEY"), help="API Key（默认读环境变量）")
    p.add_argument("--out-dir", type=Path, default=DEFAULT_OUT, help="输出目录")
    p.add_argument("--timeout", type=int, default=DEFAULT_TIMEOUT_SEC, help="HTTP 超时（秒）")
    p.add_argument("--force", action="store_true", help="忽略当日已成功记录，仍发起请求（慎用）")
    p.add_argument("--no-ndjson", action="store_true", help="不额外写入 NDJSON")
    p.add_argument("--validate-only", action="store_true", help="仅校验当日（或 --day）已落盘文件")
    p.add_argument("--day", default=None, help="日期 YYYYMMDD，默认今天")
    return p.parse_args()


def main() -> int:
    args = parse_args()
    day = args.day or local_date_str()
    out_dir: Path = args.out_dir
    out_dir.mkdir(parents=True, exist_ok=True)

    if args.validate_only:
        return validate_saved_day(out_dir, day)

    existing = find_success_meta_for_day(out_dir, day)
    if existing and not args.force:
        print(
            f"今日 ({day}) 已有成功记录: {existing}\n"
            f"接口每日仅可调用一次，跳过请求。如需重拉请加 --force。"
        )
        return validate_saved_day(out_dir, day)

    if not args.api_key or not str(args.api_key).strip():
        print(
            "未配置 API Key。请设置环境变量 STEAMDT_API_KEY 或使用 --api-key。",
            file=sys.stderr,
        )
        return 1

    api_key = str(args.api_key).strip()
    print(f"请求 {API_URL} …（超时 {args.timeout}s）")
    try:
        raw_body, http_status = fetch_with_retries(api_key, args.timeout)
    except Exception as e:
        print(f"请求失败: {e}", file=sys.stderr)
        return 1

    try:
        payload = json.loads(raw_body.decode("utf-8"))
    except json.JSONDecodeError as e:
        fail_path = out_dir / f"cs2_base_{day}_FAILED_raw.bin"
        atomic_write_bytes(fail_path, raw_body)
        print(f"响应非 JSON，已保存原始字节: {fail_path}", file=sys.stderr)
        print(f"解析错误: {e}", file=sys.stderr)
        return 1

    if not isinstance(payload, dict):
        print(f"根节点应为对象，实际为 {type(payload).__name__}", file=sys.stderr)
        return 1

    items, val_errors = validate_api_payload(payload)
    if val_errors:
        fail_json = out_dir / f"cs2_base_{day}_FAILED_response.json"
        atomic_write_json(fail_json, payload)
        for msg in val_errors:
            print(f"校验失败: {msg}", file=sys.stderr)
        print(f"已保存失败响应: {fail_json}", file=sys.stderr)
        return 1

    paths = write_outputs(
        out_dir,
        day,
        raw_body,
        payload,
        items,
        http_status,
        write_ndjson=not args.no_ndjson,
    )
    print(f"已保存 {len(items)} 条饰品基础信息到: {out_dir}")
    for key in ("raw", "items", "meta", "checksums", "ndjson"):
        p = paths.get(key)
        if p and p.is_file():
            print(f"  - {p.name} ({p.stat().st_size} bytes)")
    return validate_saved_day(out_dir, day)


if __name__ == "__main__":
    sys.exit(main())
