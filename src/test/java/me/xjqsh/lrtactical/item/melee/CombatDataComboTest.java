package me.xjqsh.lrtactical.item.melee;

import me.xjqsh.lrtactical.api.melee.MeleeAction;
import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Direct tests of the public indexed lookup, independent of network or player state. */
class CombatDataComboTest {
    @Test void singleStageRepeatsForEveryHit() {
        var data = new CombatData();
        var first = new CombatData.MeleeAttackInfo();
        data.attackInfo.put(MeleeAction.LEFT, List.of(first));
        for (int hit : new int[]{0, 1, 2, 100, Integer.MAX_VALUE}) {
            assertSame(first, data.getAttackInfo(MeleeAction.LEFT, hit), "hit=" + hit);
        }
    }

    @Test void multiStageCombosWrapAndActionsAreIndependent() {
        var data = new CombatData();
        var first = new CombatData.MeleeAttackInfo(); var second = new CombatData.MeleeAttackInfo();
        var right = new CombatData.MeleeAttackInfo();
        data.attackInfo.put(MeleeAction.LEFT, List.of(first, second));
        data.attackInfo.put(MeleeAction.RIGHT, List.of(right));
        assertSame(first, data.getAttackInfo(MeleeAction.LEFT, 0));
        assertSame(second, data.getAttackInfo(MeleeAction.LEFT, 1));
        assertSame(first, data.getAttackInfo(MeleeAction.LEFT, 2));
        assertSame(second, data.getAttackInfo(MeleeAction.LEFT, 3));
        assertSame(right, data.getAttackInfo(MeleeAction.RIGHT, 2));
        assertEquals(2, data.getComboLength(MeleeAction.LEFT));
    }

    @Test void negativeAndOverflowedCountersUseFloorMod() {
        var data = new CombatData();
        var first = new CombatData.MeleeAttackInfo(); var second = new CombatData.MeleeAttackInfo();
        var third = new CombatData.MeleeAttackInfo();
        data.attackInfo.put(MeleeAction.LEFT, List.of(first, second, third));
        assertSame(third, data.getAttackInfo(MeleeAction.LEFT, -1));
        assertSame(second, data.getAttackInfo(MeleeAction.LEFT, Integer.MIN_VALUE));
    }

    @Test void missingAndEmptyActionsRemainUnavailable() {
        var data = new CombatData();
        assertNull(data.getAttackInfo(MeleeAction.LEFT, 0));
        data.attackInfo.put(MeleeAction.LEFT, List.of());
        assertNull(data.getAttackInfo(MeleeAction.LEFT, 1));
        assertEquals(0, data.getComboLength(MeleeAction.LEFT));
        assertNull(data.getAttackInfo(MeleeAction.RIGHT));
    }
}
