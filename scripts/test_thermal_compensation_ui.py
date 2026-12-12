#!/usr/bin/env python3
"""Static checks for opt-in thermal UI/resources; no Minecraft, Iris or GPU is run."""
import hashlib
import json
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]
FIXTURE = ROOT / "tests/thermal/fixtures/sister_31ebae52_thermal_coverage.vsh"
PRODUCTION = ROOT / "src/main/resources/assets/tacz/shaders/core/thermal_coverage.vsh"
FIXTURE_SHA256 = "fe17dff6ca70584de75b9a60cdc12505ffe0009f192a77f83f440dcfc4bac626"


def executable_lines(text: str) -> list[str]:
    # Both pinned shaders use only whole-line // comments. Reject changed comment
    # syntax rather than silently dropping a potentially meaningful preprocessor line.
    lines = []
    for raw in text.splitlines():
        line = raw.strip()
        if not line or line.startswith("//"):
            continue
        if "//" in line or "/*" in line or "*/" in line:
            raise ValueError("Review shader comparison for changed comment syntax")
        lines.append(line)
    return lines


class ThermalCompensationStaticTests(unittest.TestCase):
    def test_production_shader_matches_pinned_sister_executable_lines(self):
        raw = FIXTURE.read_bytes()
        self.assertEqual(FIXTURE_SHA256, hashlib.sha256(raw).hexdigest())
        self.assertEqual(executable_lines(raw.decode("utf-8")),
                         executable_lines(PRODUCTION.read_text(encoding="utf-8")))

    def test_cloth_toggle_is_default_off_and_saves_the_consumed_setting(self):
        ui = (ROOT / "src/main/java/com/tacz/guns/compat/cloth/client/RenderClothConfig.java").read_text(encoding="utf-8")
        pattern = (r'startBooleanToggle\(Component\.translatable\("config\.tacz\.client\.render\.'
                   r'scope_thermal_experimental_depth_compensation"\),\s*'
                   r'RenderConfig\.SCOPE_THERMAL_EXPERIMENTAL_DEPTH_COMPENSATION\.get\(\)\)'
                   r'(?P<body>.*?)\.build\(\)')
        match = re.search(pattern, ui, re.DOTALL)
        self.assertIsNotNone(match)
        body = match.group("body")
        self.assertIn(".setDefaultValue(false)", body)
        self.assertIn('scope_thermal_experimental_depth_compensation.desc', body)
        self.assertIn(".setSaveConsumer(RenderConfig.SCOPE_THERMAL_EXPERIMENTAL_DEPTH_COMPENSATION::set)", body)

    def test_all_three_locales_warn_about_occlusion_and_default(self):
        base = ROOT / "src/main/resources/assets/tacz/lang"
        key = "config.tacz.client.render.scope_thermal_experimental_depth_compensation"
        for locale, default, occlusion in (("en_us", "Default off", "occluders"),
                                           ("zh_cn", "默认关闭", "遮挡"),
                                           ("zh_tw", "預設關閉", "遮擋")):
            with self.subTest(locale=locale):
                values = json.loads((base / f"{locale}.json").read_text(encoding="utf-8"))
                self.assertTrue(values[key])
                self.assertIn(default, values[key + ".desc"])
                self.assertIn(occlusion, values[key + ".desc"])

    def test_both_scope_paths_still_use_the_common_capture(self):
        pip = (ROOT / "src/main/java/com/tacz/guns/client/render/scope/ScopePipRenderer.java").read_text(encoding="utf-8")
        capture = (ROOT / "src/main/java/com/tacz/guns/client/render/scope/ScopeThermalCapture.java").read_text(encoding="utf-8")
        self.assertIn("ScopeThermalCapture.finish(main,", pip)
        self.assertIn("ScopeThermalCapture.finish(iris ? main : pip,", pip)
        self.assertIn("ScopeThermalMaterial.coverage(model)", capture)
        self.assertIn("IrisThermalDepthBias.begin()", capture)


if __name__ == "__main__":
    unittest.main(verbosity=2)
