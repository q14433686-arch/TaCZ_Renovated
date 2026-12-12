#!/usr/bin/env python3
"""Static tag-contract tests with a tiny simulated resolver, not a game test.

The production file is read directly. The nested boat tag and available entity
IDs below are fixtures; actual Minecraft tag loading is covered separately by
InteractKeyBoatTagTest when the Gradle test suite runs.
"""
from __future__ import annotations

import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
WHITELIST = ROOT / "src/main/resources/data/tacz/tags/entity_type/interact_key/whitelist.json"
CHEST_BOATS = {
    "minecraft:oak_chest_boat", "minecraft:spruce_chest_boat", "minecraft:birch_chest_boat",
    "minecraft:jungle_chest_boat", "minecraft:acacia_chest_boat", "minecraft:cherry_chest_boat",
    "minecraft:dark_oak_chest_boat", "minecraft:pale_oak_chest_boat", "minecraft:mangrove_chest_boat",
    "minecraft:bamboo_chest_raft", "minecraft:poplar_chest_boat",
}


def resolve(entries: list, tags: dict[str, list[str]], known: set[str]) -> set[str]:
    """Resolve the limited, acyclic fixture shape; do not pretend to implement TagLoader."""
    found: set[str] = set()
    for entry in entries:
        value = entry if isinstance(entry, str) else entry["id"]
        required = True if isinstance(entry, str) else entry.get("required", True)
        if value.startswith("#"):
            members = tags.get(value[1:])
            if members is None:
                if required:
                    raise ValueError(f"missing required tag {value}")
                continue
            found.update(resolve(members, tags, known))
        elif value in known:
            found.add(value)
        elif required:
            raise ValueError(f"missing required entity {value}")
    return found


class InteractKeyBoatTagContract(unittest.TestCase):
    def setUp(self) -> None:
        self.data = json.loads(WHITELIST.read_text(encoding="utf-8"))
        self.entries = self.data["values"]
        self.known = {item if isinstance(item, str) else item["id"] for item in self.entries}
        self.known = {item for item in self.known if not item.startswith("#")}
        self.known.update({"minecraft:oak_boat", "minecraft:poplar_boat", "minecraft:poplar_chest_boat",
                           "fixture:modded_boat"})
        self.boats = {"minecraft:boat": ["minecraft:oak_boat", "minecraft:poplar_boat", "fixture:modded_boat"]}

    def test_inherits_vanilla_and_modded_boat_tag_members(self) -> None:
        result = resolve(self.entries, self.boats, self.known)
        self.assertTrue({"minecraft:oak_boat", "minecraft:poplar_boat", "fixture:modded_boat"} <= result)
        self.assertNotIn("fixture:unrelated", result)

    def test_uses_a_tag_not_a_stale_copy_of_vanilla_boat_ids(self) -> None:
        self.assertIn("#minecraft:boat", self.entries)
        # A datapack replacing the boat tag must also remove an old member here;
        # hard-coded duplicates silently defeat replacement semantics.
        result = resolve(self.entries, {"minecraft:boat": ["fixture:modded_boat"]}, self.known)
        self.assertIn("fixture:modded_boat", result)
        self.assertNotIn("minecraft:oak_boat", result)

    def test_chest_boats_remain_allowlisted(self) -> None:
        result = resolve(self.entries, self.boats, self.known)
        self.assertTrue(CHEST_BOATS <= result)

    def test_absent_optional_chest_does_not_discard_the_whitelist(self) -> None:
        self.known.remove("minecraft:spruce_chest_boat")
        result = resolve(self.entries, self.boats, self.known)
        self.assertIn("minecraft:poplar_boat", result)
        self.assertIn("minecraft:oak_chest_boat", result)
        self.assertNotIn("minecraft:spruce_chest_boat", result)

    def test_existing_non_boat_entries_and_merge_setting_remain(self) -> None:
        result = resolve(self.entries, self.boats, self.known)
        self.assertTrue({"minecraft:camel", "minecraft:minecart", "minecraft:chest_minecart",
                         "minecraft:item_frame", "minecraft:interaction", "minecraft:horse"} <= result)
        self.assertFalse(self.data.get("replace", False))

    def test_missing_required_boat_tag_is_not_silently_accepted(self) -> None:
        with self.assertRaisesRegex(ValueError, "missing required tag"):
            resolve(self.entries, {}, self.known)


if __name__ == "__main__":
    unittest.main(verbosity=2)
