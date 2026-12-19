#!/usr/bin/env python3
"""Static HUD3 key coverage; it does not render or translate components in Minecraft."""
import json
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]
LANG = ROOT / "src/main/resources/assets/tacz/lang"
FOREIGN = ROOT / "src/main/java/com/tacz/guns/client/tuning/foreign"
PREFIX = "gui.tacz.view_tuning."


def unique_object(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f"duplicate JSON key: {key}")
        result[key] = value
    return result


def required_suffixes():
    fixed = """page.more shape.quad quad_span more.outline more.outer more_hint
        outline_width outline_opacity outline_rgb outer outer_hint outer_length outer_gap outer_thickness
        outer_opacity outer_motion.both outer_motion.outer outer_motion.inner outer_motion.none outer_motion_hint
        share_hint foreign.copy.cs2 foreign.copy.valorant foreign.copy_hint foreign.imported foreign.exported
        foreign.copied foreign.designer_only foreign.no_shape foreign.separator foreign.dropped foreign.assumed
        foreign.assumed.screen_height foreign.assumed.length foreign.assumed.gap foreign.assumed.thickness
        foreign.game.cs2 foreign.game.valorant foreign.source.cs2 foreign.source.csgo1 foreign.source.csgo3
        foreign.source.csgo4 foreign.source.cs2_commands foreign.source.valorant""".split()
    lost = set()
    for path in FOREIGN.glob("*.java"):
        lost.update(re.findall(r'\.lost\.add\("([a-z_]+)"\)', path.read_text(encoding="utf-8")))
    return set(fixed) | {"foreign.lost." + key for key in lost}


def missing_keys(translations):
    return {PREFIX + key for key in required_suffixes()
            if not isinstance(translations.get(PREFIX + key), str) or not translations[PREFIX + key]}


class HudTranslationTest(unittest.TestCase):
    def test_three_languages_have_unique_and_nonempty_hud3_keys(self):
        for language in ("en_us", "zh_cn", "zh_tw"):
            with self.subTest(language=language):
                data = json.loads((LANG / f"{language}.json").read_text(encoding="utf-8"),
                                  object_pairs_hook=unique_object)
                self.assertEqual(set(), missing_keys(data))

    def test_missing_foreign_warning_is_detected(self):
        data = json.loads((LANG / "en_us.json").read_text(encoding="utf-8"), object_pairs_hook=unique_object)
        key = PREFIX + "foreign.lost.clamped"
        self.assertIn(key, data)
        del data[key]
        self.assertIn(key, missing_keys(data))

    def test_duplicate_json_key_is_rejected(self):
        with self.assertRaises(ValueError):
            json.loads('{"a":"one","a":"two"}', object_pairs_hook=unique_object)


if __name__ == "__main__":
    unittest.main(verbosity=2)
