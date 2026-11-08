#!/usr/bin/env python3
"""为接口中的抽象方法补充 JavaDoc。"""

from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src" / "main" / "java" / "com" / "csgo" / "trading"
INTERFACE_METHOD = re.compile(r"^(\s+)([\w<>,\s\[\]?]+)\s+(\w+)\s*\(([^)]*)\)\s*;\s*$")
CLASS_PATTERN = re.compile(r"^\s*(public\s+)?(interface|class|enum)\s+(\w+)")
ANNOTATION_PATTERN = re.compile(r"^\s*@")


def split_camel(name: str) -> str:
    return re.sub(r"([a-z])([A-Z])", r"\1 \2", name)


def method_desc(name: str) -> str:
    mapping = {
        "register": "用户注册",
        "login": "用户登录",
        "getProfile": "获取用户资料",
        "resetPassword": "重置用户密码",
        "suggest": "饰品名称搜索建议",
        "page": "分页查询",
        "importFromFile": "从文件导入饰品目录",
        "syncFromApi": "从外部 API 同步饰品目录",
        "updateCategory": "更新饰品分类",
        "updateStatus": "更新启用状态",
        "verify": "校验验证码",
        "sendCode": "发送邮箱验证码",
        "lookup": "查询 IP 归属地",
        "resolveClientIp": "解析客户端真实 IP",
        "getLogList": "查询操作日志列表",
        "getLogPage": "分页查询操作日志",
    }
    if name in mapping:
        return mapping[name]
    if name.startswith("get"):
        return f"获取{split_camel(name[3:])}"
    if name.startswith("list"):
        return f"查询{split_camel(name[4:])}列表"
    if name.startswith("page"):
        return f"分页查询{split_camel(name[4:])}"
    if name.startswith("update"):
        return f"更新{split_camel(name[6:])}"
    if name.startswith("delete"):
        return f"删除{split_camel(name[6:])}"
    if name.startswith("save"):
        return f"保存{split_camel(name[4:])}"
    return f"{split_camel(name)}相关操作"


def has_javadoc(lines: list[str], idx: int) -> bool:
    j = idx - 1
    while j >= 0 and lines[j].strip() == "":
        j -= 1
    if j >= 0 and lines[j].strip().endswith("*/"):
        return True
    return False


def make_doc(indent: str, desc: str, ret: str, params: str) -> list[str]:
    lines = [f"{indent}/**", f"{indent} * {desc}."]
    if params.strip():
        for p in params.split(","):
            p = p.strip()
            if not p:
                continue
            pname = p.split()[-1]
            lines.append(f"{indent} * @param {pname} 参数")
    if ret.strip() not in ("void", "Void"):
        lines.append(f"{indent} * @return 结果")
    lines.append(f"{indent} */")
    return lines


def process_file(path: Path) -> bool:
    content = path.read_text(encoding="utf-8")
    if "interface " not in content:
        return False
    lines = content.splitlines()
    out: list[str] = []
    changed = False
    i = 0
    while i < len(lines):
        line = lines[i]
        m = INTERFACE_METHOD.match(line)
        if m and not has_javadoc(lines, i):
            indent, ret, name, params = m.group(1), m.group(2).strip(), m.group(3), m.group(4)
            out.extend(make_doc(indent, method_desc(name), ret, params))
            changed = True
        out.append(line)
        i += 1
    if changed:
        text = "\n".join(out)
        if content.endswith("\n"):
            text += "\n"
        path.write_text(text, encoding="utf-8")
    return changed


def main() -> None:
    count = sum(process_file(f) for f in sorted(ROOT.rglob("*.java")))
    print(f"interface methods updated in {count} files")


if __name__ == "__main__":
    main()
