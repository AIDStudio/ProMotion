#!/usr/bin/env python3
"""One-time, repository-wide Pro Motion package and product identifier migration."""
from pathlib import Path
import os

ROOT = Path(__file__).resolve().parents[1]
PACKAGE_OLD = "app.absentmotion"
PACKAGE_NEW = "hu.aidstudio.promotion"
PATH_OLD = "app/absentmotion"
PATH_NEW = "hu/aidstudio/promotion"

# Rename source/package directories and product-branded native project paths.
renames = []
for path in ROOT.rglob("*"):
    if ".git" in path.parts or path == ROOT / "build":
        continue
    rel = path.relative_to(ROOT).as_posix()
    new_rel = rel.replace(PATH_OLD, PATH_NEW).replace("AbsentMotion", "ProMotion")
    if new_rel != rel:
        renames.append((path, ROOT / new_rel))

# Deepest paths first so nested package directories move without losing children.
for source, target in sorted(renames, key=lambda pair: len(pair[0].parts), reverse=True):
    if not source.exists():
        continue
    target.parent.mkdir(parents=True, exist_ok=True)
    if target.exists() and target != source:
        raise SystemExit(f"Refusing to overwrite migration target: {target}")
    source.rename(target)

# Replace package identifiers in all UTF-8 text files. Binary assets are left intact.
for path in ROOT.rglob("*"):
    if not path.is_file() or ".git" in path.parts:
        continue
    try:
        raw = path.read_bytes()
        text = raw.decode("utf-8")
    except (UnicodeDecodeError, OSError):
        continue
    updated = text.replace(PACKAGE_OLD, PACKAGE_NEW)
    updated = updated.replace(PATH_OLD, PATH_NEW)
    # Native app / test bundle identifiers and product names; project file extensions,
    # MIME types and serialized legacy project-format identifiers intentionally remain.
    updated = updated.replace("app.absentmotion.ios", "hu.aidstudio.promotion.ios")
    updated = updated.replace("AbsentMotion", "ProMotion")
    if updated != text:
        path.write_text(updated, encoding="utf-8", newline="")

# Android namespace must match the new Kotlin package and generated R/BuildConfig.
android_build = ROOT / "android/build.gradle.kts"
content = android_build.read_text(encoding="utf-8")
content = content.replace('namespace = "app.absentmotion"', f'namespace = "{PACKAGE_NEW}"')
android_build.write_text(content, encoding="utf-8", newline="")

print("Pro Motion package migration completed.")
