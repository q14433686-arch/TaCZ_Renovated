#!/usr/bin/env python3
"""Small unit tests for the blob inventory; these do not audit source semantics."""
from __future__ import annotations

import unittest

from inventory_sister_production import SISTER_COMMIT, blob_sha, classify, verify_sister


class SisterInventoryTest(unittest.TestCase):
    def setUp(self) -> None:
        self.path = "src/main/java/example/Thing.java"
        self.content = b"hello\n"
        self.sha = blob_sha(self.content)
        self.tree = {"sha": SISTER_COMMIT, "truncated": False,
                     "tree": [{"type": "blob", "mode": "100644", "path": self.path, "sha": self.sha}]}

    def test_git_blob_hash(self) -> None:
        self.assertEqual("ce013625030ba8dba906f756967f9e9ca394464a", self.sha)

    def test_relations_are_path_and_content_only(self) -> None:
        sister = {self.path: self.sha, "src/main/resources/a": "a"}
        target = {self.path: "other", "src/main/resources/b": "b"}
        rows = list(classify(sister, target))
        self.assertEqual(["different", "sister-only", "target-only"], [row[1] for row in rows])
        self.assertEqual(["java", "resource", "resource"], [row[0] for row in rows])
        self.assertEqual("same", list(classify(sister, sister))[0][1])

    def test_pinned_tree_is_checked(self) -> None:
        verify_sister({self.path: self.sha}, self.tree)
        for changed in ({"sha": "other"}, {"truncated": True}):
            with self.subTest(changed=changed), self.assertRaises(ValueError):
                verify_sister({self.path: self.sha}, self.tree | changed)

    def test_missing_extra_and_changed_blobs_are_rejected(self) -> None:
        for files in ({}, {self.path: "incorrect"}, {self.path: self.sha, "src/main/resources/extra": "x"}):
            with self.subTest(files=files), self.assertRaises(ValueError):
                verify_sister(files, self.tree)

    def test_unexpected_mode_is_rejected(self) -> None:
        tree = self.tree | {"tree": [self.tree["tree"][0] | {"mode": "120000"}]}
        with self.assertRaises(ValueError):
            verify_sister({self.path: self.sha}, tree)


if __name__ == "__main__":
    unittest.main(verbosity=2)
