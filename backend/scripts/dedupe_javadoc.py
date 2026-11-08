#!/usr/bin/env python3
"""移除重复的 JavaDoc 块，保留注解前的那一份。"""

from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src" / "main" / "java" / "com" / "csgo" / "trading"
METHOD_PATTERN = re.compile(r"^\s*(public|protected|private)\s+")
CLASS_PATTERN = re.compile(r"^\s*(public\s+)?(class|interface|enum|record)\s+\w+")


def is_annotation(line: str) -> bool:
    s = line.strip()
    return s.startswith("@") and not s.startswith("@@")


def is_javadoc_start(line: str) -> bool:
    return line.strip().startswith("/**")


def collect_javadoc(lines: list[str], start: int) -> tuple[list[str], int]:
    block = []
    i = start
    while i < len(lines):
        block.append(lines[i])
        if lines[i].strip().endswith("*/"):
            return block, i + 1
        i += 1
    return block, i


def collect_annotations(lines: list[str], start: int) -> tuple[list[str], int]:
    block = []
    i = start
    while i < len(lines) and is_annotation(lines[i]):
        block.append(lines[i])
        i += 1
    return block, i


def javadoc_text(block: list[str]) -> str:
    return "\n".join(block).strip()


def fix_file(path: Path) -> bool:
    lines = path.read_text(encoding="utf-8").splitlines()
    result: list[str] = []
    i = 0
    changed = False

    while i < len(lines):
        if is_javadoc_start(lines[i]):
            jd1, j = collect_javadoc(lines, i)
            k = j
            while k < len(lines) and lines[k].strip() == "":
                k += 1

            anns, m = collect_annotations(lines, k) if k < len(lines) else ([], k)
            n = m
            while n < len(lines) and lines[n].strip() == "":
                n += 1

            if n < len(lines) and is_javadoc_start(lines[n]):
                jd2, p = collect_javadoc(lines, n)
                q = p
                while q < len(lines) and lines[q].strip() == "":
                    q += 1
                if q < len(lines) and (
                    METHOD_PATTERN.match(lines[q]) or CLASS_PATTERN.match(lines[q])
                ):
                    result.extend(jd1)
                    result.extend(anns)
                    changed = True
                    i = p
                    continue

            # 连续两个 JavaDoc（无注解间隔）
            if n < len(lines) and is_javadoc_start(lines[n]):
                jd2, p = collect_javadoc(lines, n)
                if javadoc_text(jd1) == javadoc_text(jd2) or True:
                    result.extend(jd1)
                    changed = True
                    i = p
                    continue

        result.append(lines[i])
        i += 1

    if changed:
        text = "\n".join(result)
        if path.read_text(encoding="utf-8").endswith("\n"):
            text += "\n"
        path.write_text(text, encoding="utf-8")
    return changed


def main() -> None:
    count = sum(fix_file(f) for f in sorted(ROOT.rglob("*.java")))
    print(f"deduped {count} files")


if __name__ == "__main__":
    main()
