#!/usr/bin/env python3
"""将 JavaDoc 移动到注解之前，符合 Java 规范。"""

from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src" / "main" / "java" / "com" / "csgo" / "trading"
METHOD_PATTERN = re.compile(
    r"^\s*(public|protected|private)\s+(?:static\s+)?(?:final\s+)?(?:synchronized\s+)?"
)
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


def is_declaration_line(line: str) -> bool:
    s = line.strip()
    if CLASS_PATTERN.match(line):
        return True
    if METHOD_PATTERN.match(line):
        return True
    return False


def fix_file(path: Path) -> bool:
    lines = path.read_text(encoding="utf-8").splitlines()
    result: list[str] = []
    i = 0
    changed = False

    while i < len(lines):
        line = lines[i]

        # 模式：注解块 + JavaDoc + 方法/类声明
        if is_annotation(line):
            anns, j = collect_annotations(lines, i)
            k = j
            while k < len(lines) and lines[k].strip() == "":
                k += 1
            if k < len(lines) and is_javadoc_start(lines[k]):
                javadoc, m = collect_javadoc(lines, k)
                n = m
                while n < len(lines) and lines[n].strip() == "":
                    n += 1
                if n < len(lines) and is_declaration_line(lines[n]):
                    result.extend(javadoc)
                    if result and result[-1].strip() != "":
                        pass
                    result.extend(anns)
                    changed = True
                    i = j
                    continue

        # 模式：单个注解 + JavaDoc + 方法（Pointcut 等）
        if is_annotation(line):
            anns, j = collect_annotations(lines, i)
            if len(anns) == 1:
                k = j
                while k < len(lines) and lines[k].strip() == "":
                    k += 1
                if k < len(lines) and is_javadoc_start(lines[k]):
                    javadoc, m = collect_javadoc(lines, k)
                    n = m
                    while n < len(lines) and lines[n].strip() == "":
                        n += 1
                    if n < len(lines) and METHOD_PATTERN.match(lines[n]):
                        result.extend(javadoc)
                        result.extend(anns)
                        changed = True
                        i = j
                        continue

        result.append(line)
        i += 1

    if changed:
        text = "\n".join(result)
        if path.read_text(encoding="utf-8").endswith("\n"):
            text += "\n"
        path.write_text(text, encoding="utf-8")
    return changed


def main() -> None:
    count = 0
    for f in sorted(ROOT.rglob("*.java")):
        if fix_file(f):
            count += 1
            print(f"fixed: {f.name}")
    print(f"fixed {count} files")


if __name__ == "__main__":
    main()
