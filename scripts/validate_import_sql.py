#!/usr/bin/env python3
# -*- coding: utf-8 -*-
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sql_path = ROOT / "backend/src/main/resources/sql/import_all_data_navicat.sql"
json_path = ROOT / "饰品id_20260423（后缀更新为json）.txt"

content = sql_path.read_text(encoding="utf-8")
json_items = json.loads(json_path.read_text(encoding="utf-8"))

issues = []
warnings = []

insert_start = content.find("INSERT INTO market_item (id, good_id")
insert_part = content[insert_start:]

# Parse rows - simplified: split by "),(" pattern after first INSERT
rows_raw = re.findall(
    r"\((\d+),\s*(\d+),\s*'((?:''|[^'])*)',\s*'((?:''|[^'])*)',\s*(\d+),\s*(\d+),\s*"
    r"(?:'([^']*)'|NULL),\s*(\d+),\s*(\d+),\s*(\d+)\)",
    insert_part,
)

print(f"SQL file: {sql_path.stat().st_size/1024/1024:.2f} MB")
print(f"JSON items: {len(json_items)}")
print(f"Parsed SQL rows: {len(rows_raw)}")

if len(rows_raw) != len(json_items):
    issues.append(f"Row count mismatch: SQL={len(rows_raw)} JSON={len(json_items)}")

# Sequential id check
ids = [int(r[0]) for r in rows_raw]
good_ids = [int(r[1]) for r in rows_raw]

if ids != list(range(1, len(ids) + 1)):
    issues.append("System id is not continuous 1..N")

if len(set(ids)) != len(ids):
    issues.append(f"Duplicate system id: {len(ids) - len(set(ids))}")

if len(set(good_ids)) != len(good_ids):
    issues.append(f"Duplicate good_id: {len(good_ids) - len(set(good_ids))}")

# Match JSON by order (system id = index+1)
mismatch = 0
for i, it in enumerate(json_items):
    sys_id = i + 1
    row = rows_raw[i] if i < len(rows_raw) else None
    if not row:
        issues.append(f"Missing row for index {i}")
        break
    if int(row[0]) != sys_id:
        issues.append(f"Row {i}: system id {row[0]} != expected {sys_id}")
        mismatch += 1
    if int(row[1]) != it["id"]:
        issues.append(f"Row {i}: good_id {row[1]} != JSON id {it['id']}")
        mismatch += 1
    name = row[2].replace("''", "'")
    if name != it["name"]:
        issues.append(f"Row {i}: name mismatch")
        mismatch += 1
    hash_name = row[3].replace("''", "'")
    if hash_name != it.get("market_hash_name", ""):
        issues.append(f"Row {i}: hash mismatch")
        mismatch += 1

# L2 category refs
l2_ids = set(int(x) for x in re.findall(r"^\((\d+),\s*\d+,\s*2,", content, re.MULTILINE))
used_l2 = set(int(r[5]) for r in rows_raw)
missing_l2 = used_l2 - l2_ids
if missing_l2:
    issues.append(f"Missing L2 category refs: {sorted(missing_l2)[:5]}... total {len(missing_l2)}")

used_l1 = set(int(r[4]) for r in rows_raw)
bad_l1 = used_l1 - set(range(1, 13))
if bad_l1:
    issues.append(f"Invalid L1 ids: {bad_l1}")

# AUTO_INCREMENT
m = re.search(r"ALTER TABLE market_item AUTO_INCREMENT = (\d+)", content)
if m:
    ai = int(m.group(1))
    expected = len(rows_raw) + 1
    if ai != expected:
        issues.append(f"AUTO_INCREMENT should be {expected}, got {ai}")
else:
    warnings.append("Missing AUTO_INCREMENT reset")

# Multiple INSERT batches
insert_count = insert_part.count("INSERT INTO market_item")
print(f"INSERT batches: {insert_count}")

# Check apostrophe escaping
unescaped = re.findall(r"[^']'[^',\s\)]", insert_part[:50000])
if unescaped:
    warnings.append("Possible unescaped quotes in names")

# FK: item_category level 1 must exist (1-12) - pre-seeded in migration
print(f"good_id range: {min(good_ids)} ~ {max(good_ids)}")
print(f"system id range: {min(ids)} ~ {max(ids)}")
print(f"L2 categories defined: {len(l2_ids)}")
print(f"L2 categories used: {len(used_l2)}")

# Sample verification
print("\nSample rows:")
for r in rows_raw[:3]:
    print(f"  id={r[0]} good_id={r[1]} name={r[2][:30]}... l1={r[4]} l2={r[5]}")
print("  ...")
for r in rows_raw[-1:]:
    print(f"  id={r[0]} good_id={r[1]} name={r[2][:30]}... l1={r[4]} l2={r[5]}")

print("\n=== ISSUES ===")
if issues:
    for i in issues[:20]:
        print("ERROR:", i)
    if len(issues) > 20:
        print(f"... and {len(issues)-20} more")
else:
    print("None - script looks valid")

print("\n=== WARNINGS ===")
if warnings:
    for w in warnings:
        print("WARN:", w)
else:
    print("None")
