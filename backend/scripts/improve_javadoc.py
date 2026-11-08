#!/usr/bin/env python3
"""优化自动生成的 JavaDoc 文案。"""

from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src" / "main" / "java" / "com" / "csgo" / "trading"

REPLACEMENTS = {
    "MarketItem接口控制器": "饰品目录接口控制器",
    "Item接口控制器": "饰品库存接口控制器",
    "User接口控制器": "用户认证接口控制器",
    "Statistics接口控制器": "数据统计接口控制器",
    "Transaction接口控制器": "交易记录接口控制器",
    "OperationLog接口控制器": "操作日志接口控制器",
    "AdminConsole接口控制器": "系统控制台接口控制器",
    "ItemCategory接口控制器": "饰品分类接口控制器",
    "ItemType接口控制器": "饰品类型接口控制器",
    "MarketPrice接口控制器": "市场价格接口控制器",
    "执行page方法": "分页查询数据",
    "更新Category": "更新饰品分类",
    "更新Status": "更新启用状态",
    "导入Catalog": "从文件导入饰品目录",
    "同步FromApi": "从外部 API 同步饰品目录",
    "执行classify方法": "根据饰品名称自动识别分类与磨损",
    "解析WeaponCategory": "解析武器所属一级分类",
    "执行level1Names方法": "获取全部一级分类名称",
    "执行codeKey方法": "生成验证码 Redis 键名",
    "执行verify方法": "校验邮箱验证码",
    "执行sendCode方法": "发送邮箱验证码",
    "执行toUserVO方法": "转换为用户视图对象",
    "执行toProfileVO方法": "转换为用户资料视图对象",
    "执行buildQueryWrapper方法": "构建操作日志查询条件",
    "执行copyOf方法": "复制 IP 归属地对象",
    "执行buildInternal方法": "构建内网 IP 归属地结果",
    "执行buildUnknown方法": "构建未知归属地结果",
    "执行buildDisplay方法": "组装归属地展示文本",
    "执行parseIpApiResponse方法": "解析 ip-api 响应结果",
    "执行lookupPublicIpViaIpApi方法": "通过 ip-api 获取服务端公网 IP",
    "执行lookupPconline方法": "通过太平洋在线查询 IP 归属地",
    "执行lookupIpApi方法": "通过 ip-api 查询 IP 归属地",
    "执行isResolvablePublicIp方法": "判断是否为可解析的公网 IP",
    "执行isUnknown方法": "判断归属地结果是否未知",
    "执行firstPublicIp方法": "从代理头中提取第一个公网 IP",
    "执行normalizeIp方法": "规范化 IP 地址格式",
    "执行isUnknown方法": "判断 IP 是否未知",
    "执行applyLocation方法": "将归属地信息写入日志实体",
    "执行fillUserInfo方法": "填充认证日志用户信息",
    "执行fillForgotPasswordUser方法": "根据邮箱补全忘记密码操作用户",
    "执行buildSendCodeParams方法": "构建发送验证码日志参数",
    "执行sanitizeParams方法": "脱敏认证请求参数",
    "执行sanitizeResult方法": "脱敏认证响应结果",
    "执行extractUsername方法": "从请求参数提取用户名",
}

PARAM_REPLACEMENTS = {
    "@param id 参数": "@param id 记录 ID",
    "@param status 参数": "@param status 状态",
    "@param email 参数": "@param email 邮箱地址",
    "@param type 参数": "@param type 业务类型",
    "@param filePath 参数": "@param filePath 导入文件路径",
    "@param name 参数": "@param name 饰品名称",
    "@param weaponName 参数": "@param weaponName 武器名称",
    "@param ip 参数": "@param ip IP 地址",
    "@param request 参数": "@param request HTTP 请求",
    "@param dto 参数": "@param dto 请求体",
    "@param args 参数": "@param args 方法参数",
    "@param point 参数": "@param point 切点",
}


def split_camel(name: str) -> str:
    parts = re.sub(r"([a-z])([A-Z])", r"\1 \2", name).split()
    return "".join(parts)


def improve_exec_method(line: str) -> str:
    m = re.search(r"\* 执行(\w+)方法\.", line)
    if not m:
        return line
    method = m.group(1)
    key = f"执行{method}方法"
    if key in REPLACEMENTS:
        return line.replace(key, REPLACEMENTS[key])
    readable = split_camel(method)
    return line.replace(f"执行{method}方法", f"执行{readable}相关逻辑")


def process_file(path: Path) -> bool:
    text = path.read_text(encoding="utf-8")
    original = text
    for old, new in REPLACEMENTS.items():
        text = text.replace(f"* {old}.", f"* {new}.")
    for old, new in PARAM_REPLACEMENTS.items():
        text = text.replace(old, new)
    lines = []
    for line in text.splitlines():
        lines.append(improve_exec_method(line))
    text = "\n".join(lines)
    if path.read_text(encoding="utf-8").endswith("\n"):
        text += "\n"
    if text != original:
        path.write_text(text, encoding="utf-8")
        return True
    return False


def main() -> None:
    count = sum(process_file(f) for f in sorted(ROOT.rglob("*.java")))
    print(f"improved {count} files")


if __name__ == "__main__":
    main()
