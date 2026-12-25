#!/usr/bin/env python3
"""Verify, restore, or remove the separately recorded LRTactical resource set.

Art is All Rights Reserved, not relicensed as GPL. The non-commercial, informal
and per-author revocable basis is explained in LICENSES/LRTactical-Assets.NOTICE.md.
The ledger identifies original blobs at cd7a39ccd681f15c5953f1b76d108458fc983e7c;
the bundled result was taken from sister snapshot 1e7d2fa5b316109c5eba0a961ce436d3f99dbe28.

    python3 scripts/port_lrtactical_assets.py                 # offline verification
    python3 scripts/port_lrtactical_assets.py --original DIR  # also verify pinned source bytes
    python3 scripts/port_lrtactical_assets.py --original DIR --write  # import/restore
    python3 scripts/port_lrtactical_assets.py --remove        # remove set, restore placeholders
    python3 scripts/port_lrtactical_assets.py --verify-withdrawn  # check recorded removal

DIR is an extracted checkout of the pinned original source (or a clean checkout
at that commit). Its individual Git blob ids are checked; the directory is never
modified. All destructive operations are preflighted. Changed/unrecorded files
cause an error rather than silently overwriting or deleting somebody's work.
"""
from __future__ import annotations

import argparse
import csv
import hashlib
import json
from pathlib import Path, PurePosixPath
import stat
import sys

PIN = "cd7a39ccd681f15c5953f1b76d108458fc983e7c"
REPO = Path(__file__).resolve().parent.parent


class AssetError(Exception):
    pass


def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def git_blob(data: bytes) -> str:
    header = b"blob " + str(len(data)).encode("ascii") + b"\0"
    return hashlib.sha1(header + data).hexdigest()


def safe_relative(raw: str) -> Path:
    p = PurePosixPath(raw)
    if not raw or p.is_absolute() or any(part in (".", "..") for part in p.parts) or "\\" in raw:
        raise AssetError(f"unsafe ledger path: {raw!r}")
    return Path(*p.parts)


def encode_json(data: object) -> bytes:
    return (json.dumps(data, indent=2, ensure_ascii=False) + "\n").encode("utf-8")


def path_problem(root: Path, target: Path, *, directory: bool = False, required: bool = False) -> str | None:
    """Inspect without following links or opening special files; not an atomic safety guarantee."""
    components = [root]
    current = root
    for part in target.relative_to(root).parts:
        current /= part
        components.append(current)
    for index, current in enumerate(components):
        display = str(root) if current == root else current.relative_to(root).as_posix()
        try:
            mode = current.lstat().st_mode
        except FileNotFoundError:
            return f"missing required LR path: {display}" if required else None
        if stat.S_ISLNK(mode):
            return f"symlink in recorded LR path: {display}"
        expect_directory = index < len(components) - 1 or directory
        if expect_directory and not stat.S_ISDIR(mode):
            return f"not an ordinary directory: {display}"
        if not expect_directory and not stat.S_ISREG(mode):
            return f"not a regular file: {display}"
    return None


def has_isolated_assets(root: Path) -> bool:
    """An absent or empty ordinary directory is not a partial installation."""
    if root.is_symlink() or (root.exists() and not root.is_dir()):
        return True  # Treat an unsafe root as present, so verification rejects it.
    return root.is_dir() and any(path.is_symlink() or not path.is_dir() for path in root.rglob("*"))


def rename_leather_tags(value: object) -> None:
    if isinstance(value, dict):
        for key, item in value.items():
            if key == "tag" and item == "c:leather":
                value[key] = "c:leathers"
            else:
                rename_leather_tags(item)
    elif isinstance(value, list):
        for item in value:
            rename_leather_tags(item)


def adapted(row: dict[str, str], source: bytes) -> bytes:
    if row["adaptation"].startswith("tag "):
        data = json.loads(source)
        rename_leather_tags(data)
        return encode_json(data)
    if row["adaptation"] not in ("verbatim", ""):
        raise AssetError(f"unknown adaptation for {row['path']}: {row['adaptation']}")
    return source


class Assets:
    def __init__(self, root: Path):
        self.root = root
        self.main = root / "src/main/resources"
        self.iso = root / "src/lrtactical_assets/resources"
        self.backups = root / "src/lrtactical_placeholders/resources"
        # These files are read before the ledger can enumerate other paths. Check
        # them first so a FIFO or symlink here cannot block or redirect that read.
        for required in (root / "LRTACTICAL_ASSETS.tsv", root / "src/lrtactical_placeholders/restore.json"):
            if problem := path_problem(root, required, required=True):
                raise AssetError(problem)
        self.metadata = json.loads((root / "src/lrtactical_placeholders/restore.json").read_text(encoding="utf-8"))
        if self.metadata.get("schema") != 1:
            raise AssetError("unsupported restore metadata schema")
        with (root / "LRTACTICAL_ASSETS.tsv").open(encoding="utf-8", newline="") as f:
            self.rows = list(csv.DictReader(f, delimiter="\t"))
        seen = set()
        for row in self.rows:
            path = safe_relative(row["path"]).as_posix()
            safe_relative(row["source"])
            if path in seen:
                raise AssetError(f"duplicate ledger path: {path}")
            seen.add(path)
            if row["status"] not in ("ship", "override-main", "merge-main", "skip", "defer"):
                raise AssetError(f"unknown ledger status: {row['status']}")
            if row["status"] == "ship" and not path.startswith(("assets/lrtactical/", "data/lrtactical/")):
                raise AssetError(f"refusing isolated file outside the LR namespace: {path}")
        self.by_path = {r["path"]: r for r in self.rows}
        for path in self.metadata["backup_sha256"]:
            safe_relative(path)
            if self.by_path.get(path, {}).get("status") != "override-main":
                raise AssetError(f"backup not classified as override-main: {path}")
        for path in self.metadata["merged_keys"]:
            safe_relative(path)
            if self.by_path.get(path, {}).get("status") != "merge-main":
                raise AssetError(f"merged keys not classified as merge-main: {path}")

    def path_problems(self) -> list[str]:
        """Refuse links and special files before inspecting recorded contents.

        This is a preflight, not a defense against concurrent changes after the check.
        """
        required = {self.root / "LRTACTICAL_ASSETS.tsv", self.root / "src/lrtactical_placeholders/restore.json"}
        directories = {self.main, self.iso, self.backups}
        targets = required | directories
        for row in self.rows:
            rel = safe_relative(row["path"])
            if row["status"] == "ship":
                targets.update((self.iso / rel, self.main / rel))
            elif row["status"] == "override-main":
                targets.update((self.main / rel, self.backups / rel))
            elif row["status"] == "merge-main":
                targets.add(self.main / rel)
        errors = {problem for target in targets
                  if (problem := path_problem(self.root, target, directory=target in directories,
                                              required=target in required))}
        return sorted(errors)

    def iso_files(self) -> set[str]:
        if self.iso.is_symlink() or not self.iso.is_dir():
            return set()
        # Include special files and directory symlinks, not just ordinary files.
        return {p.relative_to(self.iso).as_posix() for p in self.iso.rglob("*") if p.is_symlink() or not p.is_dir()}

    def backup_problems(self) -> list[str]:
        errors = []
        expected_overrides = {r["path"] for r in self.rows if r["status"] == "override-main"}
        if expected_overrides != set(self.metadata["backup_sha256"]):
            errors.append("override and placeholder backup sets differ")
        for path, expected in self.metadata["backup_sha256"].items():
            f = self.backups / safe_relative(path)
            if not f.is_file() or f.is_symlink() or sha256(f.read_bytes()) != expected:
                errors.append(f"missing or changed placeholder backup: {path}")
        return errors

    def verify(self) -> list[str]:
        errors = self.path_problems()
        if errors:
            return errors
        errors = self.backup_problems()
        shipped = set()
        for row in self.rows:
            status, path = row["status"], row["path"]
            rel = safe_relative(path)
            if status in ("ship", "override-main"):
                f = (self.iso if status == "ship" else self.main) / rel
                if status == "ship":
                    shipped.add(path)
                    if (self.main / rel).exists():
                        errors.append(f"duplicate jar path in main and isolated roots: {path}")
                if not f.is_file() or f.is_symlink() or sha256(f.read_bytes()) != row["sha256"]:
                    errors.append(f"missing or changed {status}: {path}")
            elif status == "merge-main":
                f = self.main / rel
                try:
                    current = json.loads(f.read_text(encoding="utf-8"))
                    expected = self.metadata["merged_keys"][path]
                    if set(expected) != set(filter(None, row["note"].removeprefix("keys=").split(","))):
                        errors.append(f"merged key list differs from restore metadata: {path}")
                    for key, value in expected.items():
                        if key not in current or current[key] != value:
                            errors.append(f"missing or changed merged key {path}: {key}")
                except (OSError, ValueError, KeyError, TypeError) as exc:
                    errors.append(f"cannot inspect merged JSON {path}: {exc}")
        errors.extend(f"unrecorded isolated file: {p}" for p in sorted(self.iso_files() - shipped))
        return errors

    def verify_withdrawn(self) -> list[str]:
        """Check recorded removal, not skip entries, renamed copies, or legal sufficiency."""
        errors = self.path_problems()
        if errors:
            return errors
        errors = self.backup_problems()
        errors.extend(f"isolated LR file remains after withdrawal: {p}" for p in sorted(self.iso_files()))
        for row in self.rows:
            status, path = row["status"], row["path"]
            dest = self.main / safe_relative(path)
            if status == "ship":
                if dest.exists() or dest.is_symlink():
                    errors.append(f"withdrawn ship path remains in main: {path}")
            elif status == "override-main":
                expected = self.metadata["backup_sha256"].get(path)
                if (not expected or not dest.is_file() or dest.is_symlink()
                        or sha256(dest.read_bytes()) != expected):
                    errors.append(f"withdrawn placeholder not restored: {path}")
            elif status == "merge-main":
                try:
                    current = json.loads(dest.read_text(encoding="utf-8"))
                    expected = self.metadata["merged_keys"][path]
                    if not isinstance(current, dict) or not isinstance(expected, dict):
                        raise ValueError("not a JSON object")
                    if set(expected) != set(filter(None, row["note"].removeprefix("keys=").split(","))):
                        errors.append(f"merged key list differs from restore metadata: {path}")
                    remaining = set(expected) & set(current)
                    if remaining:
                        errors.append(f"withdrawn keys remain in {path}: {', '.join(sorted(remaining))}")
                except (OSError, ValueError, KeyError, TypeError) as exc:
                    errors.append(f"cannot inspect merged JSON {path}: {exc}")
        return errors

    def original_data(self, original: Path) -> dict[str, bytes]:
        result = {}
        for row in self.rows:
            path = safe_relative(row["source"])
            source = original / path
            if not source.is_file() or source.is_symlink():
                raise AssetError(f"original file missing: {source}")
            data = source.read_bytes()
            if git_blob(data) != row["source_blob"]:
                raise AssetError(f"original blob differs from pinned ledger: {row['source']}")
            if row["status"] in ("ship", "override-main"):
                data = adapted(row, data)
                if sha256(data) != row["sha256"]:
                    raise AssetError(f"adapted original differs from recorded result: {row['path']}")
                result[row["path"]] = data
            elif row["status"] == "merge-main":
                original_json = json.loads(data)
                for key, value in self.metadata["merged_keys"][row["path"]].items():
                    if key not in original_json or original_json[key] != value:
                        raise AssetError(f"merged value differs from original: {row['path']} {key}")
        return result

    def write(self, original: Path) -> None:
        unsafe = self.path_problems()
        if unsafe:
            raise AssetError("refusing import; no files were changed:\n" + "\n".join(unsafe))
        data = self.original_data(original)  # Check the entire pinned source before writing anything.
        errors = self.backup_problems()
        known_ship = {r["path"] for r in self.rows if r["status"] == "ship"}
        errors.extend(f"unrecorded isolated file: {p}" for p in sorted(self.iso_files() - known_ship))
        merges = {}
        for row in self.rows:
            status, path = row["status"], row["path"]
            rel = safe_relative(path)
            if status == "ship":
                dest = self.iso / rel
                if (self.main / rel).exists():
                    errors.append(f"duplicate jar path in main and isolated roots: {path}")
                if dest.exists() and (not dest.is_file() or dest.is_symlink() or sha256(dest.read_bytes()) != row["sha256"]):
                    errors.append(f"refusing to overwrite changed isolated file: {path}")
            elif status == "override-main":
                dest = self.main / rel
                allowed = {row["sha256"], self.metadata["backup_sha256"][path]}
                if not dest.is_file() or dest.is_symlink() or sha256(dest.read_bytes()) not in allowed:
                    errors.append(f"refusing to overwrite changed main file: {path}")
            elif status == "merge-main":
                try:
                    current = json.loads((self.main / rel).read_text(encoding="utf-8"))
                    if not isinstance(current, dict):
                        raise ValueError("not a JSON object")
                    for key, value in self.metadata["merged_keys"][path].items():
                        if key in current and current[key] != value:
                            errors.append(f"refusing to overwrite changed merged key {path}: {key}")
                        current[key] = value
                    merges[path] = encode_json(current)
                except (OSError, ValueError, TypeError) as exc:
                    errors.append(f"cannot inspect merged JSON {path}: {exc}")
        if errors:
            raise AssetError("\n".join(errors))
        for row in self.rows:
            if row["status"] in ("ship", "override-main"):
                dest = (self.iso if row["status"] == "ship" else self.main) / safe_relative(row["path"])
                dest.parent.mkdir(parents=True, exist_ok=True)
                dest.write_bytes(data[row["path"]])
        for path, value in merges.items():
            (self.main / safe_relative(path)).write_bytes(value)

    def remove(self) -> None:
        errors = self.verify()  # Includes hash checks, unrecorded files and placeholder checks.
        if errors:
            raise AssetError("refusing removal; no files were changed:\n" + "\n".join(errors))
        for row in self.rows:
            path = safe_relative(row["path"])
            if row["status"] == "ship":
                (self.iso / path).unlink()
            elif row["status"] == "override-main":
                (self.main / path).write_bytes((self.backups / path).read_bytes())
            elif row["status"] == "merge-main":
                f = self.main / path
                value = json.loads(f.read_text(encoding="utf-8"))
                for key in self.metadata["merged_keys"][row["path"]]:
                    del value[key]
                f.write_bytes(encode_json(value))
        # Only empty directories are removed, never arbitrary unrecorded content.
        if self.iso.exists():
            for directory in sorted((p for p in self.iso.rglob("*") if p.is_dir()), key=lambda p: len(p.parts), reverse=True):
                directory.rmdir()
            self.iso.rmdir()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--original", type=Path, help="extracted original LR source at the pinned commit")
    group = parser.add_mutually_exclusive_group()
    group.add_argument("--write", action="store_true", help="import/reinstall from --original")
    group.add_argument("--remove", action="store_true", help="remove verified assets and restore placeholders")
    group.add_argument("--verify-withdrawn", action="store_true", help="verify recorded removal (skip and renamed copies excluded)")
    args = parser.parse_args()
    try:
        assets = Assets(REPO)
        if args.remove:
            assets.remove()
            print("Removed ship entries, restored override placeholders and removed recorded merged keys.")
            print("Skip entries and other code/data remain: review them and the notices before distribution.")
        elif args.write:
            if not args.original:
                parser.error("--write requires --original")
            assets.write(args.original)
            print("Imported pinned resources; local unrecorded files were preserved.")
        else:
            problems = assets.verify_withdrawn() if args.verify_withdrawn else assets.verify()
            if args.original:
                assets.original_data(args.original)
            for problem in problems:
                print("FAIL", problem)
            counts = {name: sum(r["status"] == name for r in assets.rows)
                      for name in ("ship", "override-main", "merge-main", "skip", "defer")}
            print("ledger:", ", ".join(f"{k}={v}" for k, v in counts.items()))
            if args.verify_withdrawn:
                print("Recorded withdrawal only: skip entries and renamed copies are not checked.")
            print("OK" if not problems else f"{len(problems)} problem(s)")
            return 1 if problems else 0
    except (AssetError, OSError, ValueError, KeyError) as exc:
        print(f"FAIL {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
