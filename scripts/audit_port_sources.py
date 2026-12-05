#!/usr/bin/env python3
"""Create a blob-level port inventory, NOT a semantic-equivalence or completion report.

Inputs are fixed Git revisions or GitHub's recursive git-tree JSON responses.
No network requests, branch changes, source copying or checkout writes are performed.
"""
from __future__ import annotations

import argparse
from collections import Counter
import csv
import json
from pathlib import Path
import re
import subprocess

SHA = re.compile(r"[0-9a-f]{40}\Z")
BUILD_FILES = {"build.gradle", "settings.gradle", "gradle.properties"}


def in_scope(path: str) -> bool:
    return path.startswith(("src/", "tests/", "scripts/", ".github/", "gradle/")) or path in BUILD_FILES


def git_tree(ref: str) -> dict[str, str]:
    # NUL delimiters preserve whitespace in filenames. --end-of-options prevents
    # a command-line revision from becoming a Git option.
    result = subprocess.run(["git", "ls-tree", "-r", "-z", "--full-tree", "--end-of-options", ref],
                            check=True, capture_output=True)
    entries = {}
    for record in result.stdout.split(b"\0"):
        if not record:
            continue
        meta, path = record.decode("utf-8").split("\t", 1)
        _, kind, sha = meta.split()
        if kind == "blob" and in_scope(path):
            entries[path] = sha
    return entries


def api_tree(path: Path) -> dict[str, str]:
    data = json.loads(path.read_text(encoding="utf-8"))
    if data.get("truncated") is not False:
        raise ValueError(f"tree is truncated or lacks completeness marker: {path}")
    entries = {}
    for entry in data["tree"]:
        if entry["type"] != "blob":
            continue
        name, sha = entry["path"], entry["sha"]
        if not SHA.fullmatch(sha) or name.startswith("/") or ".." in name.split("/") or name in entries:
            raise ValueError(f"invalid/duplicate tree entry: {name!r}")
        entries[name] = sha
    return {name: sha for name, sha in entries.items() if in_scope(name)}


def area(path: str) -> str:
    if path.startswith("src/main/resources/assets/tacz/custom/tacz_default_gun/"):
        return "default-pack-license-review"
    if path.startswith("src/main/resources/"):
        return "resources"
    if path.startswith("src/main/java/"):
        if any(part in path for part in ("/client/", "/mixin/client/", "/meshloader/")):
            return "client-render-input"
        if any(part in path for part in ("/resource/", "/network/", "/crafting/")):
            return "resources-network-recipes"
        return "gameplay-registration-compat"
    return "build-tests-ci"


def differences(base: dict[str, str], donor: dict[str, str]):
    for path in sorted(base.keys() | donor.keys()):
        before, after = base.get(path, ""), donor.get(path, "")
        if before == after:
            continue
        change = "different" if before and after else "source-only" if after else "target-only"
        yield path, area(path), change, before, after


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base", required=True)
    parser.add_argument("--git-source", action="append", default=[], metavar="ID=REV")
    parser.add_argument("--api-source", action="append", default=[], metavar="ID=TREE_JSON")
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    base = git_tree(args.base)
    sources = {}
    for spec in args.git_source:
        key, ref = spec.split("=", 1)
        if key in sources:
            parser.error(f"duplicate source: {key}")
        sources[key] = git_tree(ref)
    for spec in args.api_source:
        key, path = spec.split("=", 1)
        if key in sources:
            parser.error(f"duplicate source: {key}")
        sources[key] = api_tree(Path(path))
    if not sources:
        parser.error("at least one source is required")
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with args.output.open("w", newline="", encoding="utf-8") as stream:
        writer = csv.writer(stream, delimiter="\t", lineterminator="\n")
        writer.writerow(("source", "path", "area", "comparison", "target_base_blob", "source_blob", "status"))
        for key, tree in sorted(sources.items()):
            rows = list(differences(base, tree))
            for row in rows:
                writer.writerow((key, *row, "OPEN-semantic-review"))
            counts = Counter(row[2] for row in rows)
            identical = sum(base.get(path) == sha for path, sha in tree.items())
            print(f"{key}: identical={identical}, delta={len(rows)}, {dict(sorted(counts.items()))}")
    print("OPEN rows are audit leads, not missing features; target-only rows are NOT deletion requests.")


if __name__ == "__main__":
    main()
