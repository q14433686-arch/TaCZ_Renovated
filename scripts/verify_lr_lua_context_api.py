#!/usr/bin/env python3
"""Check built-in LR Lua context method names against their actual Java context families.

This is a fail-closed *static* source check, not a Lua execution or Minecraft test:
it does not verify method arity, types, Lua branches, or third-party content packs.
The original art set is revocable, so its isolated scripts may legitimately be absent.
"""
from __future__ import annotations

import argparse
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
RESOURCE_ROOTS = ("src/main/resources", "src/lrtactical_assets/resources")
SCRIPT_DIR = "assets/lrtactical/scripts"
COMMON = (
    "src/main/java/com/tacz/guns/api/client/animation/statemachine/AnimationStateContext.java",
    "src/main/java/com/tacz/guns/client/animation/statemachine/ItemAnimationStateContext.java",
    "src/main/java/me/xjqsh/lrtactical/api/animation/BaseAnimationStateContext.java",
)
EXTRA = {
    "melee": (),
    "throwable": ("src/main/java/me/xjqsh/lrtactical/api/animation/ThrowableAnimationStateContext.java",),
    "consumable": ("src/main/java/me/xjqsh/lrtactical/api/animation/ConsumableAnimationStateContext.java",),
    "shield": ("src/main/java/me/xjqsh/lrtactical/api/animation/FlashShieldAnimationStateContext.java",),
}
SCRIPTS = {
    "c4_state_machine.lua": "throwable",
    "default_grenade_state_machine.lua": "throwable",
    "grenade_movement_state_machine.lua": "throwable",
    "default_melee_state_machine.lua": "melee",
    "consumable_state_machine.lua": "consumable",
    "consumable_movement_state_machine.lua": "consumable",
    "flash_shield_state_machine.lua": "shield",
}
MANDATORY = {"c4_state_machine.lua", "default_grenade_state_machine.lua", "default_melee_state_machine.lua",
             "consumable_state_machine.lua", "flash_shield_state_machine.lua"}
INHERITANCE = {
    "ItemAnimationStateContext": "AnimationStateContext",
    "BaseAnimationStateContext": "ItemAnimationStateContext",
    "ThrowableAnimationStateContext": "BaseAnimationStateContext",
    "ConsumableAnimationStateContext": "BaseAnimationStateContext",
    "FlashShieldAnimationStateContext": "BaseAnimationStateContext",
}
CALL = re.compile(r"\bcontext\s*[:.]\s*([A-Za-z_]\w*)\s*\(")
METHOD = re.compile(r"\bpublic\s+(?:(?:@\w+(?:\([^)]*\))?|static|final|synchronized|abstract|default)\s+)*"
                    r"[\w.<>\[\], ?]+?\s+([A-Za-z_]\w*)\s*\(")


def mask(source: str, lua: bool) -> str:
    """Blank comments/quoted strings while preserving offsets; reject unfinished constructs."""
    out = list(source)
    i = 0
    while i < len(source):
        if lua and source.startswith("--", i):
            start = i
            match = re.match(r"--\[(=*)\[", source[i:])
            if match:
                terminator = "]" + match.group(1) + "]"
                end = source.find(terminator, i + len(match.group(0)))
                if end < 0:
                    raise ValueError("unterminated Lua block comment")
                i = end + len(terminator)
            else:
                end = source.find("\n", i)
                i = len(source) if end < 0 else end
            out[start:i] = " " * (i - start)
        elif not lua and source.startswith(("//", "/*"), i):
            start = i
            if source.startswith("//", i):
                end = source.find("\n", i)
                i = len(source) if end < 0 else end
            else:
                end = source.find("*/", i + 2)
                if end < 0:
                    raise ValueError("unterminated Java block comment")
                i = end + 2
            out[start:i] = " " * (i - start)
        elif source[i] in "\"'":
            if not lua and source.startswith('"""', i):
                raise ValueError("Java text block requires explicit lexer review")
            start, quote = i, source[i]
            i += 1
            while i < len(source) and source[i] != quote:
                i += 2 if source[i] == "\\" else 1
            if i >= len(source):
                raise ValueError("unterminated quoted string")
            i += 1
            out[start:i] = " " * (i - start)
        elif lua and (match := re.match(r"\[(=*)\[", source[i:])):
            start = i
            terminator = "]" + match.group(1) + "]"
            end = source.find(terminator, i + len(match.group(0)))
            if end < 0:
                raise ValueError("unterminated Lua long string")
            i = end + len(terminator)
            out[start:i] = " " * (i - start)
        else:
            i += 1
    return "".join(out)


def verify(root: Path) -> list[str]:
    problems: list[str] = []
    methods: dict[str, set[str]] = {}
    for kind, extra in EXTRA.items():
        available: set[str] = set()
        for rel in (*COMMON, *extra):
            try:
                source = mask((root / rel).read_text(encoding="utf-8"), lua=False)
                name = Path(rel).stem
                parent = INHERITANCE.get(name)
                if parent and not re.search(r"\bclass\s+" + re.escape(name)
                                            + r"\s+extends\s+" + re.escape(parent) + r"\b", source):
                    problems.append(f"unexpected inheritance for {name}; expected {parent}")
                available.update(METHOD.findall(source))
            except (OSError, ValueError) as exc:
                problems.append(f"cannot inspect {rel}: {exc}")
        methods[kind] = available
    seen: set[str] = set()
    for resource_root in RESOURCE_ROOTS:
        directory = root / resource_root / SCRIPT_DIR
        for path in sorted(directory.rglob("*.lua")) if directory.exists() else []:
            name = path.name
            if name in seen:
                problems.append(f"duplicate LR script name: {name}")
                continue
            seen.add(name)
            kind = SCRIPTS.get(name)
            if kind is None:
                problems.append(f"unknown LR script context: {path.relative_to(root)}")
                continue
            try:
                calls = set(CALL.findall(mask(path.read_text(encoding="utf-8"), lua=True)))
            except (OSError, ValueError) as exc:
                problems.append(f"cannot inspect {path.relative_to(root)}: {exc}")
                continue
            for method in sorted(calls - methods[kind]):
                problems.append(f"{path.relative_to(root)}: {kind} context lacks {method}()")
            print(f"{path.relative_to(root)}: {kind}, {len(calls)} distinct context calls")
    for name in sorted(MANDATORY - seen):
        problems.append(f"missing built-in LR script: {name}")
    return problems


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--strict", action="store_true", help="fail if gaps are found")
    args = parser.parse_args()
    problems = verify(ROOT)
    for problem in problems:
        print(f"GAP: {problem}", file=sys.stderr)
    if not problems:
        print("LR built-in Lua context method names: OK (static check only)")
    return 1 if args.strict and problems else 0


if __name__ == "__main__":
    sys.exit(main())
