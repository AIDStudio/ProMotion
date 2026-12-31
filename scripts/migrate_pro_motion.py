#!/usr/bin/env python3
"""One-time, repository-wide Pro Motion package and product identifier migration."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PACKAGE_OLD = "hu.aidstudio.promotion"
PACKAGE_NEW = "hu.aidstudio.promotion"
PATH_OLD = "hu/aidstudio/promotion"
PATH_NEW = "hu/aidstudio/promotion"

# Move files (not directories) so nested paths can be migrated without collisions.
moves = []
for path in ROOT.rglob("*"):
    if not path.is_file() or ".git" in path.parts:
        continue
    rel = path.relative_to(ROOT).as_posix()
    new_rel = rel.replace(PATH_OLD, PATH_NEW).replace("ProMotion", "ProMotion")
    if new_rel != rel:
        moves.append((path, ROOT / new_rel))

for source, target in sorted(moves, key=lambda pair: len(pair[0].parts), reverse=True):
    if not source.exists():
        continue
    target.parent.mkdir(parents=True, exist_ok=True)
    if target.exists():
        raise SystemExit(f"Refusing to overwrite migration target: {target}")
    source.rename(target)

# Remove now-empty legacy package/product directories.
for path in sorted((p for p in ROOT.rglob("*") if p.is_dir() and ".git" not in p.parts),
                   key=lambda p: len(p.parts), reverse=True):
    try:
        path.rmdir()
    except OSError:
        pass

# Replace package identifiers in all UTF-8 text files. Binary assets are left intact.
for path in ROOT.rglob("*"):
    if not path.is_file() or ".git" in path.parts:
        continue
    try:
        text = path.read_bytes().decode("utf-8")
    except (UnicodeDecodeError, OSError):
        continue
    updated = text.replace(PACKAGE_OLD, PACKAGE_NEW)
    updated = updated.replace(PATH_OLD, PATH_NEW)
    # Native app / test bundle identifiers and product names; project file extensions,
    # MIME types and serialized legacy project-format identifiers intentionally remain.
    updated = updated.replace("hu.aidstudio.promotion.ios", "hu.aidstudio.promotion.ios")
    updated = updated.replace("ProMotion", "ProMotion")
    if updated != text:
        path.write_text(updated, encoding="utf-8", newline="")

android_build = ROOT / "android/build.gradle.kts"
content = android_build.read_text(encoding="utf-8")
content = content.replace('namespace = "hu.aidstudio.promotion"', f'namespace = "{PACKAGE_NEW}"')
android_build.write_text(content, encoding="utf-8", newline="")

print("Pro Motion package migration completed.")
