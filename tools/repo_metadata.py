#!/usr/bin/env python3
from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def build_tools_version(root: Path = ROOT) -> str:
    versions = set()
    for path in root.glob("*/build.gradle.kts"):
        text = path.read_text(encoding="utf-8")
        match = re.search(r'buildToolsVersion\s*=\s*"([^"]+)"', text)
        if match:
            versions.add(match.group(1))
    if len(versions) != 1:
        raise SystemExit(f"buildToolsVersion 必须只有一个统一值，当前：{sorted(versions)}")
    return versions.pop()


def expected_scopes(root: Path = ROOT) -> list[str]:
    contract_dir = root / "contract/src/main/kotlin/com/lookie/oenhance/contract"
    constants: dict[str, str] = {}
    for path in contract_dir.glob("*.kt"):
        text = path.read_text(encoding="utf-8")
        for name, value in re.findall(r'const val\s+([A-Z0-9_]+)\s*=\s*"([^"]*)"', text):
            constants[name] = value
    entry = (root / "inject/src/main/kotlin/com/lookie/oenhance/inject/YukiHookEntry.kt").read_text(encoding="utf-8")
    match = re.search(r"scope\s*=\s*\[(.*?)\]", entry, re.DOTALL)
    if not match:
        raise SystemExit("YukiHookEntry.kt 缺少 scope 声明")
    scopes = []
    for raw in match.group(1).split(","):
        token = raw.strip()
        if not token:
            continue
        if token.startswith('"') and token.endswith('"'):
            scopes.append(token[1:-1])
        elif token in constants:
            scopes.append(constants[token])
        else:
            raise SystemExit(f"无法解析作用域常量：{token}")
    if not scopes:
        raise SystemExit("YukiHookEntry.kt scope 为空")
    if len(scopes) != len(set(scopes)):
        raise SystemExit("YukiHookEntry.kt scope 存在重复项")
    return scopes


def expected_auto_hot_reload(root: Path = ROOT) -> str:
    entry = (root / "inject/src/main/kotlin/com/lookie/oenhance/inject/YukiHookEntry.kt").read_text(encoding="utf-8")
    match = re.search(r"hotReload\s*=\s*[^.\s]+\.HotReload\.([A-Z_]+)", entry)
    if not match:
        raise SystemExit("YukiHookEntry.kt 缺少 hotReload 配置")
    return "false" if match.group(1) == "NONE" else "true"
