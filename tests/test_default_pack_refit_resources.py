#!/usr/bin/env python3
"""Structural checks for the default gun pack's refit resources.

The variant / slot-adapter chain spans four folders plus language keys; a missing file is not a
build error but silently removes the option from the refit screen. These checks follow the exact
addresses the loader uses, so a half-copied pack fails here instead of in game.
"""

from __future__ import annotations

import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / "src/main/resources/assets/tacz/custom/tacz_default_gun"
NAMESPACE = "tacz"


def load(path: Path):
    return json.loads(path.read_text(encoding="utf-8"))


def address(identifier: str, kinds: str) -> str:
    namespace, _, path = identifier.partition(":")
    assert namespace == NAMESPACE, f"{identifier} is outside the {NAMESPACE} namespace"
    return path


class RefitResourceTests(unittest.TestCase):
    def test_slot_adapter_chain_is_complete(self):
        indexes = sorted((PACK / "data/tacz/index/slot_adapters").glob("*.json"))
        self.assertTrue(indexes, "the default pack must ship at least one slot adapter")
        lang = load(PACK / "assets/tacz/lang/en_us.json")
        tagged = {
            address(entry, "adapter")
            for tag in (PACK / "data/tacz/tacz_tags/attachments/adapter").glob("*.json")
            for entry in load(tag)
        }
        for path in indexes:
            index = load(path)
            display = address(index["display"], "display")
            data = address(index["data"], "data")
            self.assertTrue((PACK / f"assets/tacz/display/slot_adapters/{display}.json").is_file(),
                            f"{path.name}: display {display} is not under display/slot_adapters")
            self.assertTrue((PACK / f"data/tacz/data/slot_adapters/{data}.json").is_file(),
                            f"{path.name}: data {data} is not under data/slot_adapters")
            self.assertIn(index["name"], lang, f"{path.name}: {index['name']} has no en_us entry")
            self.assertIn(path.stem, tagged, f"{path.name}: no adapter tag lists {path.stem}")
        # No tag may name an adapter that has no index: that would offer a dead button.
        self.assertEqual(tagged, {p.stem for p in indexes},
                         "adapter tags and adapter indexes disagree")

    def test_adapter_displays_resolve_their_model_and_texture(self):
        for path in sorted((PACK / "assets/tacz/display/slot_adapters").glob("*.json")):
            display = load(path)
            model = address(display["model"], "model")
            texture = address(display["texture"], "texture")
            self.assertTrue((PACK / f"assets/tacz/geo_models/{model}.json").is_file(),
                            f"{path.name}: missing geo model {model}")
            self.assertTrue((PACK / f"assets/tacz/textures/{texture}.png").is_file(),
                            f"{path.name}: missing texture {texture}")
            self.assertIn("mount_offset", display,
                            f"{path.name}: a riser is defined by its mount offset")

    def test_adapter_tags_are_referenced_by_allow_lists(self):
        allowance = PACK / "data/tacz/tacz_tags/attachments/allow_attachments"
        referenced = set()
        for path in allowance.glob("*.json"):
            referenced.update(entry for entry in load(path) if entry.startswith("#tacz:adapter/"))
        self.assertTrue(referenced, "no gun allow list references an adapter tag")
        shipped = {f"#tacz:adapter/{path.stem}"
                   for path in (PACK / "data/tacz/tacz_tags/attachments/adapter").glob("*.json")}
        self.assertEqual(referenced - shipped, set(),
                         "an allow list references an adapter tag that does not exist")

    def test_variant_chain_is_complete(self):
        indexes = sorted((PACK / "data/tacz/index/attachment_variants").glob("*.json"))
        self.assertTrue(indexes, "the default pack must ship at least one variant")
        lang = load(PACK / "assets/tacz/lang/en_us.json")
        attachment_index = {p.stem for p in (PACK / "data/tacz/index/attachments").glob("*.json")}
        for path in indexes:
            index = load(path)
            display = address(index["display"], "display")
            data = address(index["data"], "data")
            self.assertTrue((PACK / f"assets/tacz/display/attachment_variants/{display}.json").is_file(),
                            f"{path.name}: display {display} is not under display/attachment_variants")
            self.assertTrue((PACK / f"data/tacz/data/attachment_variants/{data}.json").is_file(),
                            f"{path.name}: data {data} is not under data/attachment_variants")
            self.assertIn(index["name"], lang, f"{path.name}: {index['name']} has no en_us entry")
            targets = [address(t, "target") for t in index.get("targets", [])]
            self.assertTrue(targets or index.get("target_tags"),
                            f"{path.name}: a variant that targets nothing is never offered")
            for target in targets:
                self.assertIn(target, attachment_index, f"{path.name}: unknown target {target}")

    def test_variant_targets_only_existing_attachments(self):
        # A variant that only uses tags must still point at tags the pack actually defines.
        tags = {p.stem for p in (PACK / "data/tacz/tacz_tags/attachments").glob("*.json")}
        for path in sorted((PACK / "data/tacz/index/attachment_variants").glob("*.json")):
            for tag in load(path).get("target_tags", []):
                self.assertIn(address(tag, "tag"), tags, f"{path.name}: undefined tag {tag}")


class AdapterRuleTests(unittest.TestCase):
    """Mirror of the server rule on the shipped data: which sights each riser admits."""

    def test_shipped_risers_admit_their_declared_sights(self):
        tags = {p.stem: set(load(p)) for p in (PACK / "data/tacz/tacz_tags/attachments").glob("*.json")}
        for path in sorted((PACK / "data/tacz/index/slot_adapters").glob("*.json")):
            allowed = set()
            for entry in load(path)["allowed_attachments"]:
                if entry.startswith("#"):
                    allowed |= tags[entry[1:].partition(":")[2]]
                else:
                    allowed.add(entry.partition(":")[2])
            self.assertTrue(allowed, f"{path.name}: an adapter that admits nothing is never useful")


if __name__ == "__main__":
    unittest.main(verbosity=2)
