#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""对比 SteamDT marketHashName 与备份库 market_item.market_hash_name（CSQAQ 目录）。"""

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SQL_PATH = ROOT / "sql" / "csgo_trading_backup_20260906_204927.sql"
STEAM_PATH = ROOT / "scripts" / "data" / "steamdt" / "cs2_base" / "cs2_base_20260920_items_youpin.json"
OUT_REPORT = ROOT / "scripts" / "data" / "steamdt" / "cs2_base" / "compare_csqaq_steamdt_report.json"


def split_sql_values(chunk: str) -> list[str]:
    parts: list[str] = []
    cur: list[str] = []
    depth = 0
    in_str = False
    esc = False
    for ch in chunk:
        if esc:
            cur.append(ch)
            esc = False
            continue
        if ch == "\\" and in_str:
            esc = True
            cur.append(ch)
            continue
        if ch == "'" and not in_str:
            in_str = True
            cur.append(ch)
            continue
        if ch == "'" and in_str:
            in_str = False
            cur.append(ch)
            continue
        if not in_str:
            if ch == "(":
                if depth == 0:
                    cur = ["("]
                else:
                    cur.append(ch)
                depth += 1
                continue
            if ch == ")":
                depth -= 1
                cur.append(ch)
                if depth == 0:
                    parts.append("".join(cur))
                    cur = []
                continue
        cur.append(ch)
    return parts


def parse_tuple(t: str) -> list:
    inner = t.strip()[1:-1]
    fields: list = []
    i = 0
    n = len(inner)
    while i < n:
        while i < n and inner[i] in " \t":
            i += 1
        if i >= n:
            break
        if inner[i] == "'":
            i += 1
            buf: list[str] = []
            while i < n:
                c = inner[i]
                if c == "\\":
                    buf.append(inner[i + 1])
                    i += 2
                    continue
                if c == "'":
                    if i + 1 < n and inner[i + 1] == "'":
                        buf.append("'")
                        i += 2
                        continue
                    i += 1
                    break
                buf.append(c)
                i += 1
            fields.append("".join(buf))
        elif inner[i : i + 4] == "NULL":
            fields.append(None)
            i += 4
        else:
            j = i
            while j < n and inner[j] != ",":
                j += 1
            fields.append(inner[i:j].strip())
            i = j
        while i < n and inner[i] in " ,\t":
            i += 1
    return fields


def load_csqaq_from_sql(path: Path) -> tuple[set[str], dict[str, str], dict[str, int]]:
    text = path.read_text(encoding="utf-8", errors="replace")
    pattern = re.compile(r"INSERT INTO `market_item` VALUES (.+?);", re.S)
    hashes: set[str] = set()
    name_by_hash: dict[str, str] = {}
    good_id_by_hash: dict[str, int] = {}
    row_count = 0
    for m in pattern.finditer(text):
        for tup in split_sql_values(m.group(1)):
            f = parse_tuple(tup)
            if len(f) < 4:
                continue
            row_count += 1
            good_id_raw, name, mh = f[1], f[2], f[3]
            if not mh:
                continue
            hashes.add(mh)
            name_by_hash[mh] = name or ""
            try:
                good_id_by_hash[mh] = int(good_id_raw) if good_id_raw is not None else 0
            except (TypeError, ValueError):
                good_id_by_hash[mh] = 0
    print(f"parsed market_item rows: {row_count}, unique market_hash_name: {len(hashes)}")
    return hashes, name_by_hash, good_id_by_hash


def normalize_hash(s: str) -> str:
    return (s or "").strip()


def main() -> int:
    if not SQL_PATH.is_file():
        print(f"缺少 SQL 备份: {SQL_PATH}", file=sys.stderr)
        return 1
    if not STEAM_PATH.is_file():
        print(f"缺少 SteamDT 数据: {STEAM_PATH}", file=sys.stderr)
        return 1

    csqaq_hashes, csqaq_name, csqaq_good = load_csqaq_from_sql(SQL_PATH)
    steam_rows = json.loads(STEAM_PATH.read_text(encoding="utf-8"))
    steam_by_hash: dict[str, dict] = {}
    for r in steam_rows:
        h = normalize_hash(r.get("marketHashName"))
        if h:
            steam_by_hash[h] = r
    steam_hashes = set(steam_by_hash.keys())

    both = csqaq_hashes & steam_hashes
    only_csqaq = csqaq_hashes - steam_hashes
    only_steam = steam_hashes - csqaq_hashes

    name_mismatch: list[dict] = []
    for h in both:
        cn_csqaq = (csqaq_name.get(h) or "").strip()
        cn_steam = (steam_by_hash[h].get("name") or "").strip()
        if cn_csqaq and cn_steam and cn_csqaq != cn_steam:
            name_mismatch.append(
                {"marketHashName": h, "csqaq_name": cn_csqaq, "steamdt_name": cn_steam}
            )

    # 大小写/空白差异探测
    csqaq_lower = {h.lower(): h for h in csqaq_hashes}
    case_only_steam: list[dict] = []
    for h in only_steam:
        alt = csqaq_lower.get(h.lower())
        if alt and alt != h:
            case_only_steam.append({"steamdt": h, "csqaq": alt})

    report = {
        "csqaq_unique_market_hash_name": len(csqaq_hashes),
        "steamdt_youpin_unique_marketHashName": len(steam_hashes),
        "intersection_count": len(both),
        "only_in_csqaq_count": len(only_csqaq),
        "only_in_steamdt_count": len(only_steam),
        "csqaq_covered_by_steamdt_pct": round(len(both) / len(csqaq_hashes) * 100, 4) if csqaq_hashes else 0,
        "steamdt_already_in_csqaq_pct": round(len(both) / len(steam_hashes) * 100, 4) if steam_hashes else 0,
        "same_hash_chinese_name_mismatch_count": len(name_mismatch),
        "case_insensitive_pair_count": len(case_only_steam),
        "samples": {
            "only_csqaq": [
                {"market_hash_name": h, "name": csqaq_name.get(h)}
                for h in sorted(only_csqaq)[:20]
            ],
            "only_steamdt": [
                {
                    "marketHashName": h,
                    "name": steam_by_hash[h].get("name"),
                    "youpinItemId": steam_by_hash[h].get("youpinItemId"),
                }
                for h in sorted(only_steam)[:20]
            ],
            "name_mismatch": name_mismatch[:20],
            "case_insensitive_only_steamdt": case_only_steam[:20],
        },
    }
    OUT_REPORT.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")

    print("=== market_hash_name 对比（CSQAQ 备份 vs SteamDT 悠悠）===")
    print(f"CSQAQ 唯一 hash: {len(csqaq_hashes)}")
    print(f"SteamDT 唯一 hash: {len(steam_hashes)}")
    print(f"完全一致（字符串相等）交集: {len(both)}")
    print(f"仅在 CSQAQ: {len(only_csqaq)}")
    print(f"仅在 SteamDT（可补充候选）: {len(only_steam)}")
    print(f"同 hash 中文名不一致: {len(name_mismatch)}")
    print(f"仅大小写不同的疑似同一饰品: {len(case_only_steam)}")
    print(f"详细报告: {OUT_REPORT}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
