# -*- coding: utf-8 -*-
"""
build_package.py —— 生成"解压即用"的免安装文件夹包

原理：
    用 conda-pack 把整个 conda 环境（Python 解释器 + CarveMe + SMETANA +
    SCIP 求解器 + 所有依赖）打包并解压成一个可搬走的文件夹，再把本项目的
    源码、diamond.exe 和 start.bat 复制进去。对方解压后双击 start.bat 即可，
    不需要安装 Python，也不需要 pip install 任何东西。

使用方法（在装有 conda 的开发机上）：
    pip install conda-pack
    python build_package.py

使用 conda-pack 的 Python API，不依赖 `conda pack` 子命令，因此即使 base
环境不可写也能正常打包。

产物：
    dist/MicroBiome-Builder-package.zip  —— 发给别人的压缩包
    dist/MicroBiome-Builder/             —— 解压后的文件夹（可本地直接测试）
"""

from __future__ import annotations

import shutil
import subprocess  # 仅用于执行解压后的 conda-unpack.bat
import sys
import tarfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
ENV_NAME = "microbiome-builder"          # 要打包的 conda 环境名
DIST_DIR = ROOT / "dist"
APP_DIR = DIST_DIR / "MicroBiome-Builder"
ARCHIVE = DIST_DIR / (ENV_NAME + ".tar.gz")

# 需要一起放进包里的项目文件
APP_FILES = [
    "main.py",
    "core.py",
    "requirements.txt",
    "README.md",
    "start.bat",
]
# diamond 是独立可执行文件，必须随包携带（GUI 默认读取 tools/diamond）
APP_DIRS = ["tools"]


def main() -> None:
    if shutil.which("conda") is None:
        raise RuntimeError("找不到 conda 命令，请先安装 Miniconda/Anaconda 并配置 PATH")
    try:
        import conda_pack
    except ImportError:
        raise RuntimeError(
            "缺少 conda-pack，请先执行：pip install conda-pack"
        ) from None

    if DIST_DIR.exists():
        shutil.rmtree(DIST_DIR)
    DIST_DIR.mkdir(parents=True)

    # ---------- 1. 用 conda-pack 的 Python API 导出环境 ----------
    # 直接传环境绝对路径 prefix，绕开 conda-pack 内部调用 `conda info --json`
    # 按名字查找环境那一步；某些 conda 版本会输出多余内容导致 JSON 解析失败。
    # 本脚本应在目标环境（microbiome-builder）的 Python 下运行，此时 sys.prefix
    # 正是该环境的路径。
    env_prefix = Path(sys.prefix)
    if env_prefix.name != ENV_NAME:
        print(
            "[BUILD] 警告：当前 Python 环境是 %s，预期是 %s"
            % (env_prefix.name, ENV_NAME)
        )
    print("[BUILD] 正在打包环境：", env_prefix, "（可能需要几分钟）")
    conda_pack.pack(prefix=str(env_prefix), output=str(ARCHIVE))

    # ---------- 2. 解压到目标文件夹 ----------
    print("[BUILD] 解压环境到", APP_DIR)
    APP_DIR.mkdir(parents=True, exist_ok=True)
    with tarfile.open(ARCHIVE, "r:gz") as tar:
        tar.extractall(APP_DIR)

    # ---------- 3. 修复环境内的绝对路径（conda-pack 必须做的一步） ----------
    # 新版 conda-pack 生成的是 Scripts/conda-unpack.exe，
    # 旧版是根目录下的 conda-unpack.bat，两种都兼容。
    unpack_candidates = [
        APP_DIR / "Scripts" / "conda-unpack.exe",
        APP_DIR / "conda-unpack.bat",
    ]
    unpack_script = next((p for p in unpack_candidates if p.exists()), None)
    if unpack_script is None:
        raise RuntimeError(
            "未找到 conda-unpack 脚本，环境无法搬迁。请检查 conda-pack 安装是否正常。"
        )
    print("[BUILD] 执行", unpack_script.name)
    subprocess.run([str(unpack_script)], cwd=APP_DIR, check=True)

    # ---------- 4. 复制项目源码与 diamond ----------
    for name in APP_FILES:
        source = ROOT / name
        if source.exists():
            shutil.copy2(source, APP_DIR / name)
        else:
            print("[BUILD] 警告：缺少文件", source)
    for name in APP_DIRS:
        source = ROOT / name
        if source.exists():
            shutil.copytree(source, APP_DIR / name, dirs_exist_ok=True)

    # ---------- 5. 打包成 zip ----------
    zip_path = DIST_DIR / "MicroBiome-Builder-package"
    print("[BUILD] 生成压缩包", str(zip_path) + ".zip")
    shutil.make_archive(str(zip_path), "zip", APP_DIR)

    print("[BUILD] 完成！")
    print("  文件夹：", APP_DIR)
    print("  压缩包：", str(zip_path) + ".zip")


if __name__ == "__main__":
    main()
