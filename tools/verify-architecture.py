#!/usr/bin/env python3
from __future__ import annotations

import re
import sys
from pathlib import Path

ALLOWED_DEPENDENCIES = {
    "contract": set(),
    "domain": {"contract"},
    "data": {"contract", "domain"},
    "platform": {"contract", "domain"},
    "inject": {"contract", "domain"},
    "designsystem": set(),
    "ui": {"contract", "domain", "designsystem"},
    "app": {"contract", "domain", "data", "platform", "inject", "designsystem", "ui"},
}

FORBIDDEN_IMPORTS = {
    "contract": (r"^\s*import\s+android\.", "纯 JVM 模块不得引用 Android API"),
    "domain": (r"^\s*import\s+android\.", "纯 JVM 模块不得引用 Android API"),
    "data": (
        r"^\s*import\s+com\.lookie\.oenhance\.(ui|inject|platform)\.",
        "数据层不得依赖界面、平台或注入层",
    ),
    "platform": (
        r"^\s*import\s+com\.lookie\.oenhance\.(ui|inject|data)\.",
        "平台层不得依赖界面、数据或注入层",
    ),
    "inject": (
        r"^\s*import\s+(androidx\.|io\.github\.suqi8\.coui|io\.github\.lyxnx\.|"
        r"com\.lookie\.oenhance\.(ui|data|platform|app)\.)",
        "注入层不得引用界面库、数据层或平台层",
    ),
    "designsystem": (
        r"^\s*import\s+com\.lookie\.oenhance\.(contract|domain|data|platform|inject|ui|app)\.",
        "设计系统不得依赖业务模块",
    ),
    "ui": (
        r"^\s*import\s+com\.lookie\.oenhance\.(data|platform|inject|app)\.",
        "界面层不得绕过领域端口直接访问适配层",
    ),
}

PROJECT_DEP = re.compile(r'project\(":([^"]+)"\)')


def fail(message: str) -> None:
    print(f"[FAIL] {message}")


def main() -> int:
    if len(sys.argv) != 2:
        fail("用法：verify-architecture.py <project-root>")
        return 2

    root = Path(sys.argv[1]).resolve()
    failures = 0

    for module, allowed in ALLOWED_DEPENDENCIES.items():
        build_file = root / module / "build.gradle.kts"
        if not build_file.is_file():
            fail(f"缺少模块构建文件：{build_file}")
            failures += 1
            continue
        text = build_file.read_text(encoding="utf-8")
        actual = set(PROJECT_DEP.findall(text))
        if actual != allowed:
            missing = ", ".join(sorted(allowed - actual)) or "-"
            extra = ", ".join(sorted(actual - allowed)) or "-"
            fail(f":{module} 依赖不符合契约；缺少={missing} 多出={extra}")
            failures += 1

    for module, (pattern, reason) in FORBIDDEN_IMPORTS.items():
        source_root = root / module / "src"
        if not source_root.is_dir():
            continue
        regex = re.compile(pattern, re.MULTILINE)
        for source in source_root.rglob("*.kt"):
            match = regex.search(source.read_text(encoding="utf-8"))
            if match:
                fail(f"{source.relative_to(root)}：{reason}（{match.group(0).strip()}）")
                failures += 1

    if failures:
        print(f"架构门禁失败：{failures} 项")
        return 1

    print("架构门禁通过：依赖方向与禁止引用均符合契约")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
