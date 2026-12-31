#!/usr/bin/env python3
from __future__ import annotations

import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from repo_metadata import ROOT, build_tools_version, expected_scopes

errors: list[str] = []


def check(condition: bool, message: str) -> None:
    if not condition:
        errors.append(message)


tools_version = build_tools_version()
for workflow in sorted((ROOT / ".github/workflows").glob("*.yml")):
    text = workflow.read_text(encoding="utf-8")
    for version in re.findall(r"build-tools;([0-9.]+)", text):
        check(version == tools_version, f"{workflow.relative_to(ROOT)}: build-tools;{version} != {tools_version}")
    check("36.0.0" not in text, f"{workflow.relative_to(ROOT)} 仍有旧的 36.0.0 Build Tools 引用")

for doc in [ROOT / "README.md", ROOT / "docs/build-and-release.md"]:
    text = doc.read_text(encoding="utf-8")
    check(
        f"Build Tools `{tools_version}`" in text,
        f"{doc.relative_to(ROOT)}: 未声明 Build Tools `{tools_version}`",
    )
    check("36.0.0" not in text, f"{doc.relative_to(ROOT)}: 仍有旧的 36.0.0 Build Tools 引用")

scopes = expected_scopes()
scope_file = ROOT / ".github/lsposed/SCOPE"
scope_lines = [line.strip() for line in scope_file.read_text(encoding="utf-8").splitlines() if line.strip()]
check(len(scope_lines) == len(set(scope_lines)), ".github/lsposed/SCOPE 存在重复项")
check(set(scope_lines) == set(scopes), f".github/lsposed/SCOPE 与 YukiHookEntry 不一致：缺少 {sorted(set(scopes) - set(scope_lines))}，多余 {sorted(set(scope_lines) - set(scopes))}")
check(scope_lines == scopes, ".github/lsposed/SCOPE 顺序应与 YukiHookEntry 一致")

architecture = (ROOT / "docs/architecture.md").read_text(encoding="utf-8")
for legacy in ["HookAdapterSpec.activationFeature", "### 生命周期由 `HookAdapterSpec`"]:
    check(legacy not in architecture, f"docs/architecture.md 仍包含过时表述：{legacy}")

if errors:
    print("一致性检查失败：")
    for error in errors:
        print(f"- {error}")
    raise SystemExit(1)
print(f"一致性检查通过：Build Tools {tools_version}，{len(scopes)} 个作用域")
