#!/usr/bin/env python3
"""Static wiring checks for LR's custom melee event; not an event-bus integration test."""

from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]
MELEE = ROOT / "src/main/java/me/xjqsh/lrtactical/api/item/IMeleeWeapon.java"


def uses_marked_critical_event(source: str) -> bool:
    # This deliberately narrow check recognizes the current final static method,
    # then requires the platform result to drive the existing damage branch.
    uncommented = re.sub(r"//[^\n]*|/\*.*?\*/", "", source, flags=re.DOTALL)
    methods = re.findall(r"(?ms)^    static int hurtTarget\([^)]*\)\s*\{(.*?)^    \}", uncommented)
    if len(methods) != 1:
        return False
    body = re.sub(r"\s+", "", methods[0])
    ordered = (
        "booleancritical=attacker.canCriticalAttack(target);",
        "varcriticalEvent=me.xjqsh.lrtactical.enchantment.Backstab.fireMeleeCritical(attacker,target,critical);",
        "critical=criticalEvent.isCriticalHit();",
        "damage*=criticalEvent.getDamageMultiplier();",
    )
    positions = [body.find(part) for part in ordered]
    return all(position >= 0 for position in positions) and positions == sorted(positions) and all(
        body.count(part) == 1 for part in ordered)


class LrBackstabWiringTests(unittest.TestCase):
    def setUp(self):
        self.source = MELEE.read_text(encoding="utf-8")

    def test_custom_melee_posts_the_marked_event_and_uses_its_result(self):
        self.assertTrue(uses_marked_critical_event(self.source))

    def test_old_unmarked_dispatch_is_rejected(self):
        mutant = self.source.replace(
            "Backstab.fireMeleeCritical(attacker, target, critical)",
            "CommonHooks.fireCriticalHit(attacker, target, critical, 1F)")
        self.assertNotEqual(mutant, self.source)
        self.assertFalse(uses_marked_critical_event(mutant))

    def test_ignoring_the_result_is_rejected(self):
        mutant = self.source.replace("critical = criticalEvent.isCriticalHit();", "critical = false;")
        self.assertNotEqual(mutant, self.source)
        self.assertFalse(uses_marked_critical_event(mutant))


if __name__ == "__main__":
    unittest.main(verbosity=2)
