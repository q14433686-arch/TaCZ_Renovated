#!/usr/bin/env python3
"""Reproduce benefits AND known occlusion counterexamples for the sister thermal shader.

This is an offscreen synthetic Vulkan probe, NOT Minecraft, Iris, Complementary,
OpenGL, a physical wall, or the user's GPU. The unmodified sibling fixture is
from 31ebae52; only its includes, GLSL version, defines and, for the emulated
[-1, 1] convention, a final clip-range conversion are adapted for Vulkan.
The sibling pipeline's reverse-Z compare, depth-write, slope factor 2 and
constant factor 2 are modelled by test_thermal_depth_render.RenderProbe.

By default a reproduced counterexample is reported as XFAIL and exits 0. Use
--fail-on-known-issues for a safety gate that exits 2 when they reproduce. If
observations differ from these SwiftShader expectations the probe exits 1;
that requires investigation, not an automatic declaration of safety.
"""
from __future__ import annotations

import argparse
import hashlib
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

from test_thermal_depth_render import DYNAMIC, PROJECTION, RenderProbe, compile_shaders, count

ROOT = Path(__file__).resolve().parents[1]
FIXTURE = ROOT / "tests/thermal/fixtures/sister_31ebae52_thermal_coverage.vsh"
FIXTURE_SHA256 = "fe17dff6ca70584de75b9a60cdc12505ffe0009f192a77f83f440dcfc4bac626"


def compile_sister(validator: str, directory: Path) -> dict[str, Path]:
    raw = FIXTURE.read_bytes()
    if hashlib.sha256(raw).hexdigest() != FIXTURE_SHA256:
        raise ValueError("The pinned sister shader changed; compare it with 31ebae52 before updating the test.")
    source = raw.decode("utf-8")
    substitutions = {
        "#version 330": "#version 450",
        "#include <minecraft:dynamictransforms.glsl>": DYNAMIC,
        "#include <minecraft:projection.glsl>": PROJECTION,
    }
    for old, new in substitutions.items():
        if source.count(old) != 1:
            raise ValueError(f"Unexpected sister fixture: {old!r}")
        source = source.replace(old, new, 1)
    result: dict[str, Path] = {}
    for clip in ("zero", "negative"):
        for variant in ("slope", "nudge", "shift"):
            defines = []
            if variant in ("nudge", "shift"):
                defines.append("THERMAL_DEPTH_NUDGE")
            if variant == "shift":
                defines.append("THERMAL_FACE_SHIFT")
                if clip == "zero":
                    defines.append("THERMAL_Z_ZERO_TO_ONE")
            prefix = "".join(f"#define {define}\n" for define in defines)
            text = source.replace("#version 450\n", "#version 450\n" + prefix, 1)
            if clip == "negative":
                marker = "    texCoord0 = UV0;"
                if text.count(marker) != 1:
                    raise ValueError("Unexpected fixture output; review the clip-range adapter.")
                text = text.replace(marker, "    gl_Position.z = 0.5 * (gl_Position.z + gl_Position.w);\n" + marker, 1)
            name = f"sister-{variant}-{clip}.vert"
            glsl, spirv = directory / name, directory / (name + ".spv")
            glsl.write_text(text, encoding="utf-8")
            subprocess.run([validator, "-V", "--target-env", "vulkan1.1", "-o", str(spirv), str(glsl)],
                           check=True, capture_output=True, text=True)
            result[name] = spirv
    return result


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--validator", default=shutil.which("glslangValidator"), help="path to glslangValidator")
    parser.add_argument("--fail-on-known-issues", action="store_true", help="exit 2 when the XFAILs reproduce")
    args = parser.parse_args()
    if not args.validator:
        parser.error("provide --validator or put glslangValidator on PATH")
    try:
        import vulkan
    except ImportError as exc:
        parser.error(f"install vulkan==1.3.275.1 first: {exc}")

    with tempfile.TemporaryDirectory(prefix="tacz-sister-thermal-") as tmp:
        directory = Path(tmp)
        shaders = compile_shaders(args.validator, directory)
        shaders.update(compile_sister(args.validator, directory))
        probe = RenderProbe(vulkan, shaders)
        try:
            counterexamples = 0
            for clip in ("zero", "negative"):
                for variant in ("slope", "nudge", "shift"):
                    vertex = f"sister-{variant}-{clip}.vert"
                    probe.pipelines[(clip, f"sister-{variant}")] = probe.pipeline(vertex, "coverage.frag", True, 2.0)
                for variant in ("nudge", "shift"):
                    vertex = f"sister-{variant}-{clip}.vert"
                    probe.pipelines[(clip, f"sister-{variant}-no-bias")] = probe.pipeline(vertex, "coverage.frag", True, None)

                def regions(**kwargs) -> tuple[int, int, int]:
                    pixels = probe.render(clip, **kwargs)
                    return count(pixels, 0, 32), count(pixels, 32, 48), count(pixels, 48, 64)

                # Synthetic pack shift: its target face wrote a closer depth. The
                # sibling shift recovers the visible portion; its alpha hole stays cold.
                normal = regions(distance=20, gap=1, active=0, replay="ordinary-no-bias")
                shifted = regions(distance=20, gap=1, active=0, replay="sister-shift")
                if normal != (0, 0, 0) or shifted != (0, 0, 1024):
                    raise AssertionError(f"{clip}: shifted-face positive control changed: {normal}, {shifted}")
                print(f"{clip}: PASS synthetic shifted-face control: visible pixels 0 -> 1024; wall/hole remain 0")

                # Use a directly projected, unshifted scene, as a positive control
                # for the occluder. This isolates replay-induced depth tolerance;
                # it is not a claim about any particular shader pack's world pass.
                cases = [
                    ("face shift, d=20 gap=0.01", dict(distance=20, gap=0.01, scene="wall"), "sister-shift", 2048),
                    ("fixed nudge, other entity, d=160 gap=0.1", dict(distance=160, gap=0.1, scene="wall", entity_id=12345), "sister-nudge", 2048),
                    ("slope 2, angled face, d=20 gap=0.01", dict(distance=20, gap=0.01, scene="wall", slope=1), "sister-slope", 128),
                    ("face shift, d=320 gap=1", dict(distance=320, gap=1, scene="wall"), "sister-shift", 2048),
                ]
                for label, config, replay, expected in cases:
                    baseline = regions(**config, replay="ordinary-no-bias")
                    actual = regions(**config, replay=replay)
                    if baseline[0] != 0 or actual[0] != expected:
                        raise AssertionError(f"{clip} {label}: wall baseline/actual {baseline[0]}/{actual[0]} (expected 0/{expected})")
                    print(f"{clip}: XFAIL {label}: {actual[0]}/2048 synthetic wall pixels hot (baseline 0)")
                    counterexamples += 1

                # Confirm nudge/face shift can leak even with hardware depth bias
                # fully disabled; this avoids attributing every failure to slope 2.
                for replay, config in (
                    ("sister-nudge-no-bias", dict(distance=160, gap=0.1, scene="wall", entity_id=12345)),
                    ("sister-shift-no-bias", dict(distance=20, gap=0.01, scene="wall")),
                ):
                    if regions(**config, replay=replay)[0] != 2048:
                        raise AssertionError(f"{clip}: no-hardware-bias control changed for {replay}")
                print(f"{clip}: PASS diagnostic controls: fixed/face shader nudges leak even without hardware bias")

                blocker = dict(distance=160, gap=1, scene="wall", entity_id=12345, blocker_gap=0.1)
                baseline = regions(**blocker, replay="ordinary-no-bias")
                actual = regions(**blocker, replay="sister-nudge")
                if baseline[2] != 0 or actual[2] != 1024:
                    raise AssertionError(f"{clip}: closer non-terrain blocker changed: {baseline}, {actual}")
                print(f"{clip}: XFAIL closer non-terrain blocker: {actual[2]}/1024 pixels hot (baseline 0)")
                counterexamples += 1
            print(f"KNOWN OPEN: {counterexamples} synthetic occlusion counterexamples; this is not a safety approval.")
            print("The fixture is the sister shader, not a production change or a real-game/GPU test.")
        finally:
            probe.close()
    return 2 if args.fail_on_known_issues else 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except subprocess.CalledProcessError as exc:
        print(exc.stdout or "", exc.stderr or "", file=sys.stderr)
        raise
