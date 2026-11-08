#!/usr/bin/env python3
"""压缩 Java 源文件中多余的空行，保留方法之间的正常分隔。"""

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src" / "main" / "java"


def normalize(content: str) -> str:
    lines = content.splitlines()
    result: list[str] = []
    i = 0
    while i < len(lines):
        line = lines[i]
        stripped = line.strip()

        # JavaDoc 块内：去掉仅含 " *" 或空的行，保留段落用 <p> 即可
        if stripped.startswith("/**") or (result and result[-1].strip().startswith("/**")):
            block = [line]
            i += 1
            while i < len(lines) and "*/" not in lines[i - 1] if i > 0 else True:
                if i >= len(lines):
                    break
                block.append(lines[i])
                if "*/" in lines[i]:
                    i += 1
                    break
                i += 1
            cleaned = []
            for bl in block:
                bs = bl.strip()
                if bs in ("*", "/**", "*/") or bs == "":
                    if cleaned and cleaned[-1].strip() == "/**":
                        cleaned.append(bl)
                    continue
                if bs == "*":
                    continue
                cleaned.append(bl.rstrip())
            if cleaned and cleaned[-1].strip() != "*/":
                # ensure closing
                pass
            result.extend(cleaned)
            continue

        if stripped == "":
            if result and result[-1].strip() == "":
                i += 1
                continue
            result.append("")
            i += 1
            continue

        result.append(line.rstrip())
        i += 1

    text = "\n".join(result)
    if content.endswith("\n"):
        text += "\n"
    return text


def main() -> None:
    for path in sorted(ROOT.rglob("*.java")):
        original = path.read_text(encoding="utf-8")
        normalized = normalize(original)
        if normalized != original:
            path.write_text(normalized, encoding="utf-8")
            print(f"normalized: {path.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
