#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""从饰品 JSON 生成分类 + market_item 导入 SQL"""

import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
JSON_FILE = ROOT / "饰品id_20260423（后缀更新为json）.txt"
OUT_DIR = ROOT / "backend" / "src" / "main" / "resources" / "sql"

L1_IDS = {
    "步枪": 1, "手枪": 2, "冲锋枪": 3, "狙击枪": 4, "霰弹枪": 5,
    "机枪": 6, "匕首": 7, "手套": 8, "印花": 9, "武器箱": 10,
    "探员": 11, "其他": 12,
}

WEAPON_MAP = {}
for w in ["AK-47", "M4A4", "M4A1-S", "M4A1", "AUG", "SG 553", "加利尔 AR", "法玛斯"]:
    WEAPON_MAP[w] = "步枪"
for w in ["沙漠之鹰", "格洛克 18 型", "USP 消音版", "P250", "Tec-9", "FN57", "CZ75", "R8 左轮手枪", "双持贝瑞塔", "电击枪"]:
    WEAPON_MAP[w] = "手枪"
for w in ["MP7", "MP9", "MAC-10", "UMP-45", "P90", "PP-野牛"]:
    WEAPON_MAP[w] = "冲锋枪"
for w in ["AWP", "SSG 08", "SCAR-20", "G3SG1"]:
    WEAPON_MAP[w] = "狙击枪"
for w in ["Nova", "XM1014", "MAG-7", "截短霰弹枪"]:
    WEAPON_MAP[w] = "霰弹枪"
for w in ["M249", "内格夫"]:
    WEAPON_MAP[w] = "机枪"

KNIFE_KEYWORDS = ["刺刀", "蝴蝶刀", "折叠刀", "穿肠刀", "猎杀者匕首", "弯刀", "鲍伊猎刀",
                  "暗影双匕", "短剑", "熊刀", "锯齿爪刀", "系绳匕首", "求生匕首", "流浪者匕首", "廓尔喀刀", "爪子刀"]
WEAR_RE = re.compile(r"\((崭新出厂|略有磨损|久经沙场|破损不堪|战痕累累)\)$")


def resolve_weapon_category(weapon: str) -> str:
    weapon = weapon.strip()
    if weapon in WEAPON_MAP:
        return WEAPON_MAP[weapon]
    for k, v in WEAPON_MAP.items():
        if weapon.startswith(k):
            return v
    if any(x in weapon for x in ["刺刀", "刀", "匕首"]):
        return "匕首"
    if "手套" in weapon:
        return "手套"
    return "其他"


def extract_knife_or_glove(name: str) -> str:
    part = name.split(" | ")[0].strip() if " | " in name else name
    idx = part.find("（★）")
    if idx > 0:
        return part[:idx].strip()
    return part.replace("（★）", "").strip()


def classify(name: str) -> dict:
    name = (name or "").strip()
    wear = None
    m = WEAR_RE.search(name)
    if m:
        wear = m.group(1)
    stat = 1 if "StatTrak" in name else 0
    souvenir = 1 if ("纪念品" in name or "souvenir" in name.lower()) else 0

    if name.startswith("印花 |"):
        return {"l1": "印花", "l2": "印花", "wear": wear, "stat": stat, "souvenir": souvenir}
    if "印花胶囊" in name:
        return {"l1": "印花", "l2": name, "wear": wear, "stat": stat, "souvenir": souvenir}
    if name.endswith("武器箱"):
        return {"l1": "武器箱", "l2": name, "wear": wear, "stat": stat, "souvenir": souvenir}
    if "探员" in name or name.startswith("指挥官") or "特警" in name:
        l2 = name.split(" | ")[0].strip() if " | " in name else name
        return {"l1": "探员", "l2": l2, "wear": wear, "stat": stat, "souvenir": souvenir}
    if "手套" in name and "（★）" in name:
        return {"l1": "手套", "l2": extract_knife_or_glove(name), "wear": wear, "stat": stat, "souvenir": souvenir}
    if "（★）" in name and any(k in name for k in KNIFE_KEYWORDS):
        return {"l1": "匕首", "l2": extract_knife_or_glove(name), "wear": wear, "stat": stat, "souvenir": souvenir}
    if " | " in name:
        wp = name.split(" | ")[0].strip()
        wp = wp.replace("（StatTrak™）", "").replace("StatTrak™", "").strip()
        return {"l1": resolve_weapon_category(wp), "l2": wp, "wear": wear, "stat": stat, "souvenir": souvenir}
    if "（★）" in name:
        return {"l1": "匕首", "l2": extract_knife_or_glove(name), "wear": wear, "stat": stat, "souvenir": souvenir}
    return {"l1": "其他", "l2": name[:100] if name else "其他", "wear": wear, "stat": stat, "souvenir": souvenir}


def esc(s: str) -> str:
    if s is None:
        return "NULL"
    return "'" + str(s).replace("\\", "\\\\").replace("'", "''") + "'"


def main():
    print(f"Reading {JSON_FILE}...")
    content = JSON_FILE.read_text(encoding="utf-8")
    items = json.loads(content)
    print(f"Total items: {len(items)}")

    # 二级分类 ID 从 100 起
    l2_map = {}  # (l1_id, l2_name) -> l2_id
    next_l2_id = 100
    classified = []
    system_id = 1

    for it in items:
        good_id = it["id"]
        name = it["name"]
        hash_name = it.get("market_hash_name", "")
        c = classify(name)
        l1_id = L1_IDS[c["l1"]]
        key = (l1_id, c["l2"])
        if key not in l2_map:
            l2_map[key] = next_l2_id
            next_l2_id += 1
        classified.append({
            "id": system_id,
            "good_id": good_id,
            "name": name,
            "hash": hash_name,
            "l1_id": l1_id,
            "l2_id": l2_map[key],
            "wear": c["wear"],
            "stat": c["stat"],
            "souvenir": c["souvenir"],
        })
        system_id += 1

    OUT_DIR.mkdir(parents=True, exist_ok=True)

    # --- 01 一级分类（若已执行 migration_v2 可跳过）---
    l1_sql = OUT_DIR / "01_item_category_l1.sql"
    l1_sql.write_text("""-- 一级分类（若 migration_v2 已执行可跳过）
USE csgo_trading;
INSERT IGNORE INTO item_category (id, parent_id, level, category_name, sort_order) VALUES
(1, NULL, 1, '步枪', 1),(2, NULL, 1, '手枪', 2),(3, NULL, 1, '冲锋枪', 3),(4, NULL, 1, '狙击枪', 4),
(5, NULL, 1, '霰弹枪', 5),(6, NULL, 1, '机枪', 6),(7, NULL, 1, '匕首', 7),(8, NULL, 1, '手套', 8),
(9, NULL, 1, '印花', 9),(10, NULL, 1, '武器箱', 10),(11, NULL, 1, '探员', 11),(12, NULL, 1, '其他', 99);
""", encoding="utf-8")

    # --- 02 二级分类 ---
    l2_lines = ["USE csgo_trading;", "SET NAMES utf8mb4;", ""]
    l2_lines.append("-- CSQAQ 源数据存在重复中文名，不能以 name 做唯一键")
    l2_lines.append("SET @exist := (SELECT COUNT(*) FROM information_schema.statistics")
    l2_lines.append("    WHERE TABLE_SCHEMA = 'csgo_trading' AND TABLE_NAME = 'market_item' AND INDEX_NAME = 'uk_name');")
    l2_lines.append("SET @sql := IF(@exist > 0, 'ALTER TABLE market_item DROP INDEX uk_name', 'SELECT 1');")
    l2_lines.append("PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;")
    l2_lines.append("SET @exist := (SELECT COUNT(*) FROM information_schema.statistics")
    l2_lines.append("    WHERE TABLE_SCHEMA = 'csgo_trading' AND TABLE_NAME = 'market_item' AND INDEX_NAME = 'idx_name');")
    l2_lines.append("SET @sql := IF(@exist = 0, 'ALTER TABLE market_item ADD INDEX idx_name (name(191))', 'SELECT 1');")
    l2_lines.append("PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;")
    l2_lines.append("")
    l2_lines.append("-- 清空旧二级分类与目录（首次导入；若需保留请注释下面两行）")
    l2_lines.append("DELETE FROM market_item;")
    l2_lines.append("DELETE FROM item_category WHERE level = 2;")
    l2_lines.append("")
    l2_lines.append("INSERT INTO item_category (id, parent_id, level, category_name, sort_order) VALUES")

    l2_values = []
    for (l1_id, l2_name), l2_id in sorted(l2_map.items(), key=lambda x: x[1]):
        l2_values.append(f"({l2_id}, {l1_id}, 2, {esc(l2_name)}, 0)")
    # 分批写入 VALUES，每批 500
    batch_size = 500
    for i in range(0, len(l2_values), batch_size):
        batch = l2_values[i:i + batch_size]
        if i > 0:
            l2_lines.append("INSERT INTO item_category (id, parent_id, level, category_name, sort_order) VALUES")
        l2_lines.append(",\n".join(batch) + ";")
        l2_lines.append("")

    l2_file = OUT_DIR / "02_item_category_l2.sql"
    l2_file.write_text("\n".join(l2_lines), encoding="utf-8")
    print(f"Level-2 categories: {len(l2_map)} -> {l2_file}")

    # --- 03 market_item 分批 ---
    item_files = []
    batch_size = 1000
    for bi in range(0, len(classified), batch_size):
        batch = classified[bi:bi + batch_size]
        part = bi // batch_size + 1
        lines = ["USE csgo_trading;", "SET NAMES utf8mb4;", ""]
        lines.append(f"-- market_item 第 {part} 批 ({len(batch)} 条)")
        lines.append("-- id=系统内部目录ID, good_id=CSQAQ第三方平台ID")
        lines.append("INSERT INTO market_item (id, good_id, name, market_hash_name, category_l1_id, category_l2_id, wear_level, is_stattrak, is_souvenir, status) VALUES")
        vals = []
        for row in batch:
            wear = esc(row["wear"]) if row["wear"] else "NULL"
            vals.append(
                f"({row['id']}, {row['good_id']}, {esc(row['name'])}, {esc(row['hash'])}, "
                f"{row['l1_id']}, {row['l2_id']}, {wear}, {row['stat']}, {row['souvenir']}, 1)"
            )
        lines.append(",\n".join(vals) + ";")
        fpath = OUT_DIR / f"03_market_item_part{part:02d}.sql"
        fpath.write_text("\n".join(lines), encoding="utf-8")
        item_files.append(fpath.name)
        print(f"  {fpath.name}: {len(batch)} items")

    # --- 00 执行说明 ---
    readme = OUT_DIR / "00_README_执行顺序.txt"
    readme.write_text(f"""CSQAQ 饰品目录 SQL 导入说明
========================
饰品总数：{len(items)}
二级分类数：{len(l2_map)}

字段说明（market_item 表）：
  id       = 系统内部目录ID（本系统主键，导入时显式指定 1~{len(items)}）
  good_id  = CSQAQ 第三方平台饰品ID（来自 JSON 的 id 字段）

执行顺序（在 csgo_trading 库）：
1. 确保已执行 migration_v2.sql（建表 + 一级分类）
2. 02_item_category_l2.sql 或 import_all_data_navicat.sql
""", encoding="utf-8")

    # 统计
    from collections import Counter
    l1_stats = Counter(c["l1"] for c in (classify(it["name"]) for it in items))
    stats_file = OUT_DIR / "04_import_stats.txt"
    stats_file.write_text("一级分类统计:\n" + "\n".join(f"  {k}: {v}" for k, v in sorted(l1_stats.items(), key=lambda x: -x[1])), encoding="utf-8")

    print(f"\nDone. Output: {OUT_DIR}")
    print(f"Stats: {stats_file}")

    # --- 合并 Navicat 单文件 ---
    navicat = OUT_DIR / "import_all_data_navicat.sql"
    parts = [
        "-- CSQAQ 饰品目录 Navicat 一键导入",
        f"-- 饰品 {len(items)} 条 | 二级分类 {len(l2_map)} 个",
        "-- id=系统内部目录ID | good_id=CSQAQ第三方平台ID",
        "-- 执行前请确保已运行 migration_v2.sql",
        "USE csgo_trading;",
        "SET NAMES utf8mb4;",
        "",
    ]
    l2_content = l2_file.read_text(encoding="utf-8")
    idx = l2_content.find("-- CSQAQ 源数据存在重复中文名")
    if idx < 0:
        idx = l2_content.find("DELETE FROM market_item")
    parts.append(l2_content[idx:].strip())
    parts.append("")
    parts.append("-- ========== market_item 饰品数据 ==========")
    for f in sorted(OUT_DIR.glob("03_market_item_part*.sql")):
        content = f.read_text(encoding="utf-8")
        start = content.find("INSERT INTO market_item")
        if start >= 0:
            parts.append(content[start:].strip())
            parts.append("")
    parts.append(f"ALTER TABLE market_item AUTO_INCREMENT = {len(items) + 1};")
    navicat.write_text("\n".join(parts), encoding="utf-8")
    print(f"Navicat file: {navicat} ({navicat.stat().st_size / 1024 / 1024:.2f} MB)")


if __name__ == "__main__":
    main()
