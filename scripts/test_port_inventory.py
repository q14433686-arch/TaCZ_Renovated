#!/usr/bin/env python3
"""Test inventory completeness/rejection rules without fetching any repository."""
import json
from pathlib import Path
import tempfile
import unittest

from audit_port_sources import api_tree, differences, in_scope


class PortInventoryTests(unittest.TestCase):
    def tree(self, **changes):
        tree = {"truncated": False, "tree": [
            {"type": "blob", "path": "src/main/java/Example.java", "sha": "a" * 40},
            {"type": "blob", "path": "README.md", "sha": "b" * 40},
            {"type": "tree", "path": "src", "sha": "c" * 40}]}
        tree.update(changes)
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "tree.json"
            path.write_text(json.dumps(tree))
            return api_tree(path)

    def test_tree_filters_only_out_of_scope_entries(self):
        self.assertEqual({"src/main/java/Example.java": "a" * 40}, self.tree())

    def test_truncated_and_unmarked_trees_are_rejected(self):
        for flag in (True, None):
            with self.subTest(flag=flag), self.assertRaises(ValueError):
                self.tree(truncated=flag)

    def test_bad_hash_duplicate_or_traversal_is_rejected(self):
        entry = {"type": "blob", "path": "src/Example.java", "sha": "a" * 40}
        for rows in ([{**entry, "sha": "not-a-blob"}], [entry, entry],
                     [{**entry, "path": "src/../secret"}], [{**entry, "path": "/src/Example.java"}]):
            with self.subTest(rows=rows), self.assertRaises(ValueError):
                self.tree(tree=rows)

    def test_differences_are_bidirectional_and_stably_sorted(self):
        base = {"src/z": "a", "src/a": "b", "src/b": "c"}
        donor = {"src/a": "b", "src/b": "d", "src/c": "e"}
        rows = list(differences(base, donor))
        self.assertEqual(["src/b", "src/c", "src/z"], [row[0] for row in rows])
        self.assertEqual(["different", "source-only", "target-only"], [row[2] for row in rows])
        self.assertEqual(("a", ""), rows[2][-2:])

    def test_scope_includes_tests_ci_and_build_not_just_production_java(self):
        for path in ("tests/example", ".github/workflows/build.yml", "gradle.properties",
                     "scripts/check.py", "src/main/resources/model.json", "src/test/java/Test.java"):
            self.assertTrue(in_scope(path), path)
        self.assertFalse(in_scope("latest.log"))


if __name__ == "__main__":
    unittest.main(verbosity=2)
