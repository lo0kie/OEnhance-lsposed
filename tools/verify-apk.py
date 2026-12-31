#!/usr/bin/env python3
from __future__ import annotations

import argparse
import os
import subprocess
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from repo_metadata import ROOT, build_tools_version, expected_auto_hot_reload, expected_scopes

PACKAGE_NAME = "io.github.lo0kie.oenhance"
ENTRY_CLASS = "com.lookie.oenhance.inject.OEnhanceYukiHookEntry"
RELEASE_FINGERPRINT = "2febcf33d742aaad58f76dd9e071cfc80f0ee3377180513f858d532b7bece678"


def fail(message: str) -> None:
    print(f"APK 校验失败：{message}", file=sys.stderr)
    raise SystemExit(1)


def find_build_tool(name: str) -> str:
    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if not sdk:
        fail("缺少 ANDROID_HOME")
    base = Path(sdk) / "build-tools"
    suffixes = ["", ".exe", ".bat", ".cmd"] if os.name == "nt" else [""]
    preferred_dir = base / build_tools_version(ROOT)
    for suffix in suffixes:
        preferred = preferred_dir / f"{name}{suffix}"
        if preferred.exists():
            return str(preferred)
    candidates = []
    if base.exists():
        for suffix in suffixes:
            candidates.extend(base.glob(f"*/{name}{suffix}"))
    if not candidates:
        fail(f"找不到 {name}（Build Tools {build_tools_version(ROOT)}）")
    return str(sorted(candidates, reverse=True)[0])


def run(args: list[str]) -> str:
    if os.name == "nt" and args and Path(args[0]).suffix.lower() in {".bat", ".cmd"}:
        args = [os.environ.get("COMSPEC", "cmd.exe"), "/c", *args]
    result = subprocess.run(args, capture_output=True, text=True)
    if result.returncode != 0:
        fail(f"命令失败：{' '.join(args)}\n{result.stdout}\n{result.stderr}")
    return result.stdout


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--apk", required=True)
    parser.add_argument("--version-name")
    parser.add_argument("--version-code")
    parser.add_argument("--release", action="store_true")
    parser.add_argument("--check-abi", action="store_true")
    args = parser.parse_args()
    apk = Path(args.apk)
    if not apk.is_file() or apk.stat().st_size == 0:
        fail(f"APK 不存在或为空：{apk}")

    try:
        with zipfile.ZipFile(apk) as archive:
            bad = archive.testzip()
            if bad is not None:
                fail(f"ZIP 损坏：{bad}")
            names = archive.namelist()

            def read_text(entry: str) -> str:
                return archive.read(entry).decode("utf-8").replace("\r", "")

            java_init = read_text("META-INF/xposed/java_init.list").strip()
            if java_init != ENTRY_CLASS:
                fail(f"java_init.list 不正确：{java_init}")
            actual_scope = sorted(line.strip() for line in read_text("META-INF/xposed/scope.list").splitlines() if line.strip())
            expected_scope = sorted(expected_scopes())
            if actual_scope != expected_scope:
                fail(f"scope.list 与源码声明不一致：缺少 {sorted(set(expected_scope) - set(actual_scope))}，多余 {sorted(set(actual_scope) - set(expected_scope))}")
            module_prop = read_text("META-INF/xposed/module.prop").splitlines()
            hot_reload = expected_auto_hot_reload()
            for line in ["minApiVersion=101", "targetApiVersion=102", "staticScope=true", f"autoHotReload={hot_reload}"]:
                if line not in module_prop:
                    fail(f"module.prop 缺少 {line}")
            if args.check_abi:
                bad_libs = [name for name in names if name.startswith("lib/") and not name.startswith("lib/arm64-v8a/")]
                if bad_libs:
                    fail(f"包含非 arm64-v8a 原生库：{bad_libs[:5]}")
    except KeyError as error:
        fail(f"APK 缺少入口：{error}")

    apksigner = find_build_tool("apksigner")
    run([apksigner, "verify", "--verbose", str(apk)])
    certs = run([apksigner, "verify", "--print-certs", str(apk)])
    if args.release:
        if "CN=Android Debug" in certs:
            fail("Release APK 仍使用 Android Debug 签名")
        fingerprint = ""
        for line in certs.splitlines():
            if "SHA-256 digest:" in line:
                fingerprint = line.split("SHA-256 digest:", 1)[1].strip().lower().replace(":", "").replace(" ", "")
        if fingerprint != RELEASE_FINGERPRINT:
            fail(f"Release APK 签名指纹不匹配：{fingerprint or 'unknown'}")

    if args.version_name or args.version_code:
        if not args.version_name or not args.version_code:
            fail("版本校验必须同时提供 --version-name 与 --version-code")
        aapt = find_build_tool("aapt")
        badging = run([aapt, "dump", "badging", str(apk)])
        first_line = badging.splitlines()[0]
        print(first_line)
        expected = f"package: name='{PACKAGE_NAME}' versionCode='{args.version_code}' versionName='{args.version_name}'"
        if expected not in first_line:
            fail("APK 包名或版本信息与标签不一致")
    print("APK 校验通过")


if __name__ == "__main__":
    main()
