#!/usr/bin/env python3
"""Safely deduplicate repeated vanilla keybind rows without resetting Minecraft settings.

Default target: the user's OneClient-NeoForge Prism instance.
Only repeated lines whose property starts with "key_" are changed. For a repeated
key ID, the final occurrence is retained (the latest value in options.txt).
A timestamped backup is created before any write.
"""
from __future__ import annotations

import argparse
from datetime import datetime
from pathlib import Path
import shutil
import sys


DEFAULT_OPTIONS = (
    Path.home()
    / ".local/share/PrismLauncher/instances/OneClient-NeoForge/minecraft/options.txt"
)


def property_key(line: bytes) -> bytes | None:
    content = line.rstrip(b"\r\n")
    key, separator, _value = content.partition(b":")
    if separator and key.startswith(b"key_"):
        return key
    return None


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--options",
        type=Path,
        default=DEFAULT_OPTIONS,
        help="Path to options.txt (defaults to the OneClient-NeoForge Prism instance).",
    )
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Report duplicates without changing the file.",
    )
    args = parser.parse_args()
    options = args.options.expanduser()

    if not options.is_file():
        print(f"ERROR: options.txt was not found: {options}", file=sys.stderr)
        print("Pass the actual path with --options.", file=sys.stderr)
        return 2

    original = options.read_bytes()
    lines = original.splitlines(keepends=True)
    last_index: dict[bytes, int] = {}
    counts: dict[bytes, int] = {}

    for index, line in enumerate(lines):
        key = property_key(line)
        if key is None:
            continue
        last_index[key] = index
        counts[key] = counts.get(key, 0) + 1

    duplicates = {key: count for key, count in counts.items() if count > 1}
    if not duplicates:
        print(f"No duplicate keybind rows found. Nothing changed: {options}")
        return 0

    kept: list[bytes] = []
    removed = 0
    for index, line in enumerate(lines):
        key = property_key(line)
        if key in duplicates and last_index[key] != index:
            removed += 1
            continue
        kept.append(line)

    print(f"Found {len(duplicates)} duplicated keybind ID(s); removing {removed} older row(s).")
    for key, count in sorted(duplicates.items()):
        display = key.decode("utf-8", errors="replace")
        print(f"  {display}: {count} rows -> keeping the final row")

    if args.dry_run:
        print("Dry run only; options.txt was not changed.")
        return 0

    stamp = datetime.now().strftime("%Y%m%d-%H%M%S")
    backup = options.with_name(f"{options.name}.before-oneconfig-keybind-sync.{stamp}")
    suffix = 1
    while backup.exists():
        backup = options.with_name(
            f"{options.name}.before-oneconfig-keybind-sync.{stamp}.{suffix}"
        )
        suffix += 1

    temp = options.with_name(options.name + ".oneconfig-keybind-sync.tmp")
    try:
        shutil.copy2(options, backup)
        with temp.open("wb") as stream:
            stream.write(b"".join(kept))
        temp.replace(options)
    except OSError as exc:
        try:
            temp.unlink(missing_ok=True)
        except OSError:
            pass
        print(f"ERROR: could not safely update options.txt: {exc}", file=sys.stderr)
        print(f"Original backup, if created: {backup}", file=sys.stderr)
        return 1

    print(f"Updated {options}")
    print(f"Backup: {backup}")
    print("All non-keybind settings were preserved; no config reset was performed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
