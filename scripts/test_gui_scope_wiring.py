#!/usr/bin/env python3
"""Structural guard for GUI scopes; does not execute Minecraft or mixin transformation."""

import json
from pathlib import Path
import unittest

import run_isolated_tests

ROOT = Path(__file__).resolve().parents[1]
SCREEN = ROOT / "src/main/java/com/tacz/guns/mixin/client/ScreenExtractMixin.java"
GUI_EXTRACT = ROOT / "src/main/java/com/tacz/guns/mixin/client/GuiExtractMixin.java"
GUI = ROOT / "src/main/java/com/tacz/guns/mixin/client/GuiRendererMixin.java"
GPU = ROOT / "src/main/java/cn/sh1rocu/tacz/compat/meshloader/render/PolyMeshGpuRenderer.java"
MIXINS = ROOT / "src/main/resources/tacz.mixins.json"


class GuiScopeWiringTests(unittest.TestCase):
    def test_screen_scope_wraps_the_final_dispatch_entrypoint(self):
        source = SCREEN.read_text(encoding="utf-8")
        self.assertIn('@WrapMethod(method = "extractRenderStateWithTooltipAndSubtitles")', source)
        self.assertNotIn('@Inject(method = "extractRenderState"', source)
        self.assertIn("original.call(graphics)", source)  # 26.4: single-argument Screen method
        self.assertIn("ScreenRenderTracker.beginExtract()", source)
        self.assertIn("finally", source)
        self.assertIn("ScreenRenderTracker.endExtract()", source)

    def test_gui_extraction_scope_is_registered(self):
        self.assertIn("client.GuiExtractMixin", json.loads(MIXINS.read_text(encoding="utf-8"))["client"])
        source = GUI_EXTRACT.read_text(encoding="utf-8")
        self.assertIn("@Mixin(Gui.class)", source)
        self.assertIn('@WrapMethod(method = "extractRenderState")', source)
        self.assertIn("RenderDistance.beginGuiPhase()", source)
        self.assertIn("original.call(deltaTracker, shouldRenderLevel, resourcesLoaded)", source)
        self.assertIn("finally", source)
        self.assertIn("RenderDistance.endGuiPhase()", source)

    def test_deferred_gui_renderer_scope_is_registered(self):
        self.assertIn("client.GuiRendererMixin", json.loads(MIXINS.read_text(encoding="utf-8"))["client"])
        source = GUI.read_text(encoding="utf-8")
        self.assertIn("@Mixin(GuiRenderer.class)", source)
        self.assertIn('@WrapMethod(method = "render")', source)
        self.assertIn("RenderDistance.beginGuiPhase()", source)
        self.assertIn("original.call()", source)
        self.assertIn("finally", source)
        self.assertIn("RenderDistance.endGuiPhase()", source)

    def test_both_gpu_routes_respect_all_gui_scopes(self):
        for name in ("shouldSubmitGpu", "shouldSubmitGpuWorld"):
            with self.subTest(method=name):
                self.assertIn("RenderDistance.isGuiRender()", run_isolated_tests.extract_method(GPU, name))


if __name__ == "__main__":
    unittest.main(verbosity=2)
