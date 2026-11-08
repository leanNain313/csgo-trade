#!/usr/bin/env python3
"""为后端 Java 源码批量补充类级与方法级 JavaDoc 注释。"""

from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src" / "main" / "java" / "com" / "csgo" / "trading"

HTTP_DESC = {
    "GetMapping": "查询",
    "PostMapping": "创建/提交",
    "PutMapping": "更新",
    "DeleteMapping": "删除",
    "PatchMapping": "部分更新",
    "RequestMapping": "处理请求",
}

NAME_HINTS = [
    (re.compile(r"^get(.+)$"), lambda m: f"获取{m.group(1)}"),
    (re.compile(r"^list(.+)$"), lambda m: f"查询{m.group(1)}列表"),
    (re.compile(r"^page(.+)$"), lambda m: f"分页查询{m.group(1)}"),
    (re.compile(r"^find(.+)$"), lambda m: f"查找{m.group(1)}"),
    (re.compile(r"^query(.+)$"), lambda m: f"查询{m.group(1)}"),
    (re.compile(r"^search(.+)$"), lambda m: f"搜索{m.group(1)}"),
    (re.compile(r"^count(.+)$"), lambda m: f"统计{m.group(1)}数量"),
    (re.compile(r"^create(.+)$"), lambda m: f"创建{m.group(1)}"),
    (re.compile(r"^add(.+)$"), lambda m: f"新增{m.group(1)}"),
    (re.compile(r"^save(.+)$"), lambda m: f"保存{m.group(1)}"),
    (re.compile(r"^update(.+)$"), lambda m: f"更新{m.group(1)}"),
    (re.compile(r"^delete(.+)$"), lambda m: f"删除{m.group(1)}"),
    (re.compile(r"^remove(.+)$"), lambda m: f"移除{m.group(1)}"),
    (re.compile(r"^import(.+)$"), lambda m: f"导入{m.group(1)}"),
    (re.compile(r"^export(.+)$"), lambda m: f"导出{m.group(1)}"),
    (re.compile(r"^sync(.+)$"), lambda m: f"同步{m.group(1)}"),
    (re.compile(r"^send(.+)$"), lambda m: f"发送{m.group(1)}"),
    (re.compile(r"^verify(.+)$"), lambda m: f"校验{m.group(1)}"),
    (re.compile(r"^validate(.+)$"), lambda m: f"验证{m.group(1)}"),
    (re.compile(r"^build(.+)$"), lambda m: f"构建{m.group(1)}"),
    (re.compile(r"^parse(.+)$"), lambda m: f"解析{m.group(1)}"),
    (re.compile(r"^format(.+)$"), lambda m: f"格式化{m.group(1)}"),
    (re.compile(r"^apply(.+)$"), lambda m: f"应用{m.group(1)}"),
    (re.compile(r"^fill(.+)$"), lambda m: f"填充{m.group(1)}"),
    (re.compile(r"^resolve(.+)$"), lambda m: f"解析{m.group(1)}"),
    (re.compile(r"^lookup(.+)$"), lambda m: f"查询{m.group(1)}"),
    (re.compile(r"^handle(.+)$"), lambda m: f"处理{m.group(1)}"),
    (re.compile(r"^load(.+)$"), lambda m: f"加载{m.group(1)}"),
    (re.compile(r"^warm(.+)$"), lambda m: f"预热{m.group(1)}"),
    (re.compile(r"^cache(.+)$"), lambda m: f"缓存{m.group(1)}"),
    (re.compile(r"^clear(.+)$"), lambda m: f"清除{m.group(1)}"),
    (re.compile(r"^refresh(.+)$"), lambda m: f"刷新{m.group(1)}"),
    (re.compile(r"^execute(.+)$"), lambda m: f"执行{m.group(1)}"),
    (re.compile(r"^run(.+)$"), lambda m: f"运行{m.group(1)}"),
    (re.compile(r"^init(.+)$"), lambda m: f"初始化{m.group(1)}"),
    (re.compile(r"^is(.+)$"), lambda m: f"判断是否为{m.group(1)}"),
    (re.compile(r"^has(.+)$"), lambda m: f"判断是否包含{m.group(1)}"),
    (re.compile(r"^to(.+)$"), lambda m: f"转换为{m.group(1)}"),
    (re.compile(r"^copy(.+)$"), lambda m: f"复制{m.group(1)}"),
    (re.compile(r"^sanitize(.+)$"), lambda m: f"脱敏处理{m.group(1)}"),
    (re.compile(r"^extract(.+)$"), lambda m: f"提取{m.group(1)}"),
    (re.compile(r"^attach(.+)$"), lambda m: f"附加{m.group(1)}"),
]

EXACT_NAMES = {
    "main": "应用启动入口",
    "run": "执行主逻辑",
    "around": "环绕通知，记录操作日志",
    "authLogPointcut": "认证日志切点定义",
    "operationLogPointcut": "业务操作日志切点定义",
    "preHandle": "请求前置拦截处理",
    "postHandle": "请求后置处理",
    "afterCompletion": "请求完成后清理",
    "addInterceptors": "注册拦截器",
    "addCorsMappings": "配置跨域规则",
    "lookup": "查询 IP 归属地",
    "resolveClientIp": "从请求中解析客户端真实 IP",
    "getClientIp": "从 HTTP 请求中提取客户端 IP",
    "isInternalIp": "判断是否为内网 IP",
    "isValidIp": "校验 IP 格式是否有效",
    "login": "用户登录",
    "logout": "用户登出",
    "register": "用户注册",
    "me": "获取当前登录用户信息",
    "resetPassword": "重置用户密码",
    "sendCode": "发送邮箱验证码",
    "suggest": "饰品名称搜索建议",
    "success": "构建成功响应",
    "error": "构建失败响应",
    "getDescription": "获取操作类型描述",
    "isAdmin": "判断当前用户是否为管理员",
    "getUserId": "获取当前登录用户 ID",
    "getUsername": "获取当前登录用户名",
    "getRole": "获取当前登录用户角色",
    "setUserId": "设置当前线程用户 ID",
    "setUsername": "设置当前线程用户名",
    "setRole": "设置当前线程用户角色",
    "clear": "清除当前线程用户上下文",
}

METHOD_PATTERN = re.compile(
    r"^(\s*)(public|protected|private)\s+(?:static\s+)?(?:final\s+)?(?:synchronized\s+)?"
    r"(?:<[^>]+>\s+)?[\w\<\>\[\],\s\.?]+\s+(\w+)\s*\("
)

CLASS_PATTERN = re.compile(r"^(public\s+)?(class|interface|enum|record)\s+(\w+)")
ANNOTATION_PATTERN = re.compile(r"^\s*@\w+")


def split_camel(name: str) -> str:
    parts = re.sub(r"([a-z])([A-Z])", r"\1 \2", name).split()
    return "".join(parts)


def class_desc(class_name: str, kind: str) -> str:
    if class_name.endswith("Controller"):
        return f"{class_name.replace('Controller', '')}接口控制器"
    if class_name.endswith("ServiceImpl"):
        return f"{class_name.replace('ServiceImpl', '')}服务实现类"
    if class_name.endswith("Service"):
        return f"{class_name.replace('Service', '')}服务接口"
    if class_name.endswith("Mapper"):
        return f"{class_name.replace('Mapper', '')}数据访问层"
    if class_name.endswith("Entity"):
        return f"{class_name.replace('Entity', '')}实体"
    if class_name.endswith("DTO"):
        return f"{class_name.replace('DTO', '')}数据传输对象"
    if class_name.endswith("VO"):
        return f"{class_name.replace('VO', '')}视图对象"
    if class_name.endswith("Properties"):
        return f"{class_name.replace('Properties', '')}配置属性"
    if class_name.endswith("Config"):
        return f"{class_name.replace('Config', '')}配置类"
    if class_name.endswith("Interceptor"):
        return f"{class_name.replace('Interceptor', '')}拦截器"
    if class_name.endswith("Aspect"):
        return f"{class_name.replace('Aspect', '')}切面"
    if class_name.endswith("Exception"):
        return f"{class_name}异常"
    if class_name.endswith("Constants"):
        return f"{class_name.replace('Constants', '')}常量定义"
    if class_name.endswith("Util") or class_name.endswith("Utils"):
        return f"{class_name}工具类"
    if kind == "enum":
        return f"{class_name}枚举"
    if kind == "interface":
        return f"{class_name}接口"
    return f"{class_name}"


def method_desc(method_name: str, class_name: str, annotations: list[str]) -> str:
    if method_name in EXACT_NAMES:
        return EXACT_NAMES[method_name]

    for ann in annotations:
        if ann in HTTP_DESC:
            path = ""
            for a in annotations:
                m = re.search(rf"@{ann}\((?:value\s*=\s*)?[\"']([^\"']+)[\"']", a)
                if m:
                    path = m.group(1)
                    break
            action = HTTP_DESC[ann]
            base = class_name.replace("Controller", "")
            if path:
                return f"{action}{base}接口：{path}"
            return f"{action}{base}相关数据"

    for pattern, builder in NAME_HINTS:
        m = pattern.match(method_name)
        if m:
            tail = split_camel(m.group(1)) if m.lastindex else ""
            return builder(m).replace(m.group(1), tail) if tail else builder(m)

    if method_name.startswith("set") and len(method_name) > 3:
        return f"设置{split_camel(method_name[3:])}"

    return f"执行{split_camel(method_name)}方法"


def has_javadoc(lines: list[str], idx: int) -> bool:
    j = idx - 1
    while j >= 0 and lines[j].strip() == "":
        j -= 1
    while j >= 0 and ANNOTATION_PATTERN.match(lines[j]):
        j -= 1
        while j >= 0 and lines[j].strip() == "":
            j -= 1
    if j >= 0 and lines[j].strip().endswith("*/"):
        k = j
        while k >= 0 and "/**" not in lines[k]:
            k -= 1
        return k >= 0
    return False


def find_class_name(lines: list[str]) -> tuple[str, str]:
    for line in lines:
        m = CLASS_PATTERN.search(line)
        if m:
            return m.group(3), m.group(2)
    return "Unknown", "class"


def make_javadoc(indent: str, desc: str, params: list[str] | None = None, returns: str | None = None) -> list[str]:
    out = [f"{indent}/**", f"{indent} * {desc}."]
    if params:
        for p in params:
            out.append(f"{indent} * @param {p} 参数")
    if returns:
        out.append(f"{indent} * @return {returns}")
    out.append(f"{indent} */")
    return out


def extract_method_info(signature: str) -> tuple[list[str], str | None]:
    params = []
    if "(" in signature and ")" in signature:
        inside = signature[signature.index("(") + 1 : signature.rindex(")")]
        if inside.strip():
            for part in inside.split(","):
                part = part.strip()
                if not part:
                    continue
                tokens = part.split()
                if tokens:
                    name = tokens[-1].replace("...", "")
                    params.append(name.lstrip("@"))
    ret = None
    m = re.search(r"(public|protected|private)\s+(?:static\s+)?(?:final\s+)?(?:<[^>]+>\s+)?([\w\<\>\[\],\s\.?]+)\s+\w+\s*\(", signature)
    if m:
        ret_type = m.group(2).strip()
        if ret_type not in ("void", "Void"):
            ret = ret_type
    return params, ret


def collect_annotations(lines: list[str], start: int) -> tuple[list[str], int]:
    anns: list[str] = []
    i = start
    while i < len(lines) and ANNOTATION_PATTERN.match(lines[i]):
        anns.append(lines[i].strip())
        i += 1
        while i < len(lines) and lines[i].strip() == "":
            i += 1
    return anns, i


def process_file(path: Path) -> bool:
    text = path.read_text(encoding="utf-8")
    lines = text.splitlines()
    class_name, class_kind = find_class_name(lines)

    changed = False
    out: list[str] = []
    i = 0
    class_documented = False

    while i < len(lines):
        line = lines[i]

        if not class_documented:
            m = CLASS_PATTERN.search(line)
            if m and not has_javadoc(lines, i):
                indent = re.match(r"^(\s*)", line).group(1)
                desc = class_desc(m.group(3), m.group(2))
                out.extend(make_javadoc(indent, desc))
                changed = True
                class_documented = True

        if METHOD_PATTERN.match(line) or (
            i + 1 < len(lines) and METHOD_PATTERN.match(line + lines[i + 1][:1] if False else line)
        ):
            # multi-line signature support
            sig_lines = [line]
            j = i + 1
            while j < len(lines) and ";" not in sig_lines[-1] and "{" not in sig_lines[-1]:
                if lines[j].strip().startswith("@"):
                    break
                sig_lines.append(lines[j])
                if "{" in lines[j] or ";" in lines[j]:
                    break
                j += 1
            signature = " ".join(x.strip() for x in sig_lines)
            mm = METHOD_PATTERN.match(sig_lines[0])
            if mm and " class " not in signature and " interface " not in signature and " enum " not in signature:
                method_name = mm.group(3)
                if method_name not in ("if", "for", "while", "switch", "catch"):
                    anns, ann_end = collect_annotations(lines, i)
                    method_start = i if not anns else i - len(anns)
                    while method_start > 0 and lines[method_start - 1].strip() == "":
                        method_start -= 1
                    if not has_javadoc(lines, method_start if anns else i):
                        indent = mm.group(1)
                        desc = method_desc(method_name, class_name, anns)
                        params, ret = extract_method_info(signature)
                        doc = make_javadoc(indent, desc, params if params else None, ret)
                        if anns:
                            # insert before annotations
                            out = out[: len(out) - len(anns) - (1 if out and out[-1] == line else 0)]
                            # rebuild: tricky - simpler insert before current anns block
                        insert_at = len(out)
                        # backtrack if annotations already added
                        if anns and out and out[-len(anns):] == lines[i - len(anns):i]:
                            out = out[: -len(anns)]
                            out.extend(doc)
                            out.extend(lines[i - len(anns):i])
                        else:
                            out.extend(doc)
                        changed = True

        out.append(line)
        i += 1

    # second pass - cleaner implementation
    return changed


def process_file_v2(path: Path) -> bool:
    original = path.read_text(encoding="utf-8")
    lines = original.splitlines()
    class_name, class_kind = find_class_name(lines)

    result: list[str] = []
    i = 0
    changed = False

    while i < len(lines):
        line = lines[i]

        # class-level javadoc
        if CLASS_PATTERN.search(line) and not has_javadoc(lines, i):
            indent = re.match(r"^(\s*)", line).group(1)
            result.extend(make_javadoc(indent, class_desc(class_name, class_kind)))
            changed = True

        # detect method block with optional leading annotations
        if METHOD_PATTERN.match(line):
            block_start = i
            anns: list[str] = []
            k = i - 1
            while k >= 0:
                if lines[k].strip() == "":
                    k -= 1
                    continue
                if ANNOTATION_PATTERN.match(lines[k]):
                    anns.insert(0, lines[k].strip())
                    k -= 1
                    continue
                break
            method_line_idx = i
            if anns:
                block_start = k + 1
                while block_start < len(lines) and lines[block_start].strip() == "":
                    block_start += 1

            sig_lines = [line]
            j = i + 1
            while j < len(lines) and "{" not in sig_lines[-1] and ";" not in sig_lines[-1]:
                if ANNOTATION_PATTERN.match(lines[j]):
                    break
                sig_lines.append(lines[j])
                j += 1
            signature = " ".join(s.strip() for s in sig_lines)
            mm = METHOD_PATTERN.match(sig_lines[0])
            if mm:
                method_name = mm.group(3)
                if not has_javadoc(lines, block_start):
                    indent = mm.group(1)
                    desc = method_desc(method_name, class_name, anns)
                    params, ret = extract_method_info(signature)
                    result.extend(make_javadoc(indent, desc, params if params else None, ret))
                    changed = True

        result.append(line)
        i += 1

    if changed:
        path.write_text("\n".join(result) + ("\n" if original.endswith("\n") else ""), encoding="utf-8")
    return changed


def main() -> None:
    files = sorted(ROOT.rglob("*.java"))
    updated = 0
    for f in files:
        if process_file_v2(f):
            updated += 1
            print(f"updated: {f.relative_to(ROOT.parent.parent.parent)}")
    print(f"done: {updated}/{len(files)} files updated")


if __name__ == "__main__":
    main()
