#!/usr/bin/env python3
"""Inventory path/blob differences, NOT semantic or loader-compatibility equivalence.

Inputs are a locally extracted sister tree and the GitHub recursive tree JSON
for the pinned commit below. This script makes no network requests. It verifies
all sister production blobs against that tree before comparing them to the
current working tree. The output lists every differing production Java/resource
path; byte-identical paths are counted but omitted. A path can have an adapted
implementation elsewhere, so none of the output rows is a portability verdict.
"""
from __future__ import annotations

import argparse
import csv
import hashlib
import json
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SISTER_COMMIT = "31ebae52ee49eabb89d0934503f70aa5e6caabba"
PREFIXES = ("src/main/java/", "src/main/resources/")


def blob_sha(data: bytes) -> str:
    header = b"blob " + str(len(data)).encode("ascii") + b"\0"
    return hashlib.sha1(header + data).hexdigest()


def snapshot(root: Path) -> dict[str, str]:
    result: dict[str, str] = {}
    for prefix in PREFIXES:
        directory = root / prefix
        if not directory.is_dir():
            raise ValueError(f"Missing production directory: {directory}")
        for path in directory.rglob("*"):
            if path.is_symlink():
                raise ValueError(f"Unexpected symlink; examine its Git mode first: {path}")
            if path.is_file():
                result[path.relative_to(root).as_posix()] = blob_sha(path.read_bytes())
    return result


def verify_sister(snapshot_hashes: dict[str, str], tree: dict) -> None:
    if tree.get("sha") != SISTER_COMMIT or tree.get("truncated") is not False:
        raise ValueError("The sister tree is truncated or not the pinned commit.")
    entries = [item for item in tree["tree"] if item["type"] == "blob" and item["path"].startswith(PREFIXES)]
    if any(item["mode"] != "100644" for item in entries):
        raise ValueError("Unexpected sister production file mode; review before comparing.")
    expected = {item["path"]: item["sha"] for item in entries}
    missing = sorted(expected.keys() - snapshot_hashes.keys())
    extra = sorted(snapshot_hashes.keys() - expected.keys())
    altered = sorted(path for path in expected.keys() & snapshot_hashes.keys()
                     if expected[path] != snapshot_hashes[path])
    if missing or extra or altered:
        raise ValueError(f"Sister snapshot mismatch: missing={missing[:5]}, extra={extra[:5]}, changed={altered[:5]}")


def classify(sister: dict[str, str], target: dict[str, str]):
    for path in sorted(sister.keys() | target.keys()):
        left, right = sister.get(path, ""), target.get(path, "")
        category = "java" if path.startswith("src/main/java/") else "resource"
        relation = ("target-only" if not left else "sister-only" if not right
                    else "same" if left == right else "different")
        yield category, relation, path, left, right


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--sister-dir", type=Path, required=True, help="extracted pinned sister source tree")
    parser.add_argument("--tree-json", type=Path, required=True, help="untruncated recursive Git tree JSON for the pinned commit")
    parser.add_argument("--output", type=Path, required=True, help="TSV output for differing paths")
    args = parser.parse_args()
    sister = snapshot(args.sister_dir.resolve())
    verify_sister(sister, json.loads(args.tree_json.read_text(encoding="utf-8")))
    target = snapshot(ROOT)
    rows = list(classify(sister, target))
    totals = Counter((category, relation) for category, relation, *_ in rows)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with args.output.open("w", newline="", encoding="utf-8") as stream:
        writer = csv.writer(stream, delimiter="\t", lineterminator="\n")
        writer.writerow(("area", "path_relation", "path", "sister_git_blob_sha1", "target_worktree_blob_sha1"))
        writer.writerows((category, relation, path, left or "-", right or "-")
                         for category, relation, path, left, right in rows if relation != "same")
    print(f"Verified {len(sister)} sister blobs against {SISTER_COMMIT}.")
    for category in ("java", "resource"):
        print(category + ": " + ", ".join(f"{relation}={totals[(category, relation)]}"
                                             for relation in ("same", "different", "sister-only", "target-only")))
    print(f"Wrote {sum(1 for row in rows if row[1] != 'same')} differing paths to {args.output}.")
    print("These are blob/path relations, not verified semantic omissions or loader-portability judgments.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
