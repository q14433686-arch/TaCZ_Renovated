#!/usr/bin/env python3
"""Mutation tests for the built-in LR Lua static context checker."""
from __future__ import annotations

import contextlib
import importlib.util
import io
from pathlib import Path
import shutil
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location("lr_lua_checker", ROOT / "scripts/verify_lr_lua_context_api.py")
checker = importlib.util.module_from_spec(spec)
assert spec.loader is not None
spec.loader.exec_module(checker)


class LrLuaContextCheckTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory(prefix="tacz-lr-lua-")
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        sources = set(checker.COMMON)
        for paths in checker.EXTRA.values():
            sources.update(paths)
        for rel in sources:
            dest = self.root / rel
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ROOT / rel, dest)
        for source_root in checker.RESOURCE_ROOTS:
            source = ROOT / source_root / checker.SCRIPT_DIR
            if source.exists():
                dest = self.root / source_root / checker.SCRIPT_DIR
                shutil.copytree(source, dest)

    def problems(self):
        with contextlib.redirect_stdout(io.StringIO()):
            return checker.verify(self.root)

    def script(self, name):
        return self.root / checker.RESOURCE_ROOTS[0] / checker.SCRIPT_DIR / name

    def test_current_scripts_and_contexts(self):
        self.assertEqual([], self.problems())

    def test_missing_method_is_reported_for_its_own_context(self):
        path = self.script("default_melee_state_machine.lua")
        path.write_text(path.read_text(encoding="utf-8") + "\ncontext:getUsingTick()\n", encoding="utf-8")
        # Other context families do define getUsingTick; a union would incorrectly pass.
        self.assertTrue(any("melee context lacks getUsingTick()" in p for p in self.problems()))

    def test_removed_inheritance_is_not_masked_by_a_union(self):
        path = self.root / checker.EXTRA["shield"][0]
        text = path.read_text(encoding="utf-8").replace("extends BaseAnimationStateContext", "extends Object")
        path.write_text(text, encoding="utf-8")
        self.assertTrue(any("unexpected inheritance for FlashShield" in p for p in self.problems()))

    def test_comments_and_strings_are_not_calls(self):
        path = self.script("default_melee_state_machine.lua")
        path.write_text(path.read_text(encoding="utf-8") + '''\n-- context:noSuchMethod()\n--[=[ context:alsoFake() ]=]\nlocal s = "context:fake()"\n''', encoding="utf-8")
        self.assertEqual([], self.problems())

    def test_unknown_script_or_missing_builtin_fails_closed(self):
        path = self.script("unknown.lua")
        path.write_text("context:getStackCount()", encoding="utf-8")
        self.assertTrue(any("unknown LR script context" in p for p in self.problems()))
        path.unlink()
        self.script("flash_shield_state_machine.lua").unlink()
        self.assertTrue(any("missing built-in LR script" in p for p in self.problems()))

    def test_withdrawn_optional_resource_scripts_can_be_absent(self):
        optional = self.root / checker.RESOURCE_ROOTS[1]
        # A fresh checkout may already be withdrawn; exercise deletion either way.
        optional.mkdir(parents=True, exist_ok=True)
        shutil.rmtree(optional)
        self.assertEqual([], self.problems())

    def test_unterminated_comment_is_reported(self):
        path = self.script("c4_state_machine.lua")
        path.write_text(path.read_text(encoding="utf-8") + "\n--[[ unfinished", encoding="utf-8")
        self.assertTrue(any("unterminated Lua block comment" in p for p in self.problems()))


if __name__ == "__main__":
    unittest.main(verbosity=2)
