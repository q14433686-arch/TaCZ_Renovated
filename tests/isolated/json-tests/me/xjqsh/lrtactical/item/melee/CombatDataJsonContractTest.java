package me.xjqsh.lrtactical.item.melee;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import me.xjqsh.lrtactical.api.melee.MeleeAction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Real CombatData and supplied Gson; collision filters are substitutes. */
class CombatDataJsonContractTest {
    private final Gson gson = new GsonBuilder()
            .registerTypeAdapter(CombatData.class, new CombatData.Deserializer()).create();

    @Test void jsonObjectAndArraySupportCyclicLookup() {
        var data = gson.fromJson("""
                {"attack_left":[{"factor":1},{"factor":2},null,{"factor":3}],
                 "attack_right":{"factor":4}}
                """, CombatData.class);
        assertEquals(3, data.getComboLength(MeleeAction.LEFT));
        assertEquals(1f, data.getAttackInfo(MeleeAction.LEFT, 3).getFactor());
        assertEquals(3f, data.getAttackInfo(MeleeAction.LEFT, -1).getFactor());
        assertEquals(4f, data.getAttackInfo(MeleeAction.RIGHT, 17).getFactor());
        assertSame(CombatData.DEFAULT_HITBOX, data.getAttackInfo(MeleeAction.LEFT).getHitbox());
    }

    @Test void malformedRootAndActionsAreRejected() {
        assertThrows(JsonParseException.class, () -> gson.fromJson("[]", CombatData.class));
        assertThrows(JsonParseException.class, () -> gson.fromJson("{\"attack_left\":42}", CombatData.class));
        var empty = gson.fromJson("{\"attack_left\":[]}", CombatData.class);
        assertNull(empty.getAttackInfo(MeleeAction.LEFT, 5));
    }
}
