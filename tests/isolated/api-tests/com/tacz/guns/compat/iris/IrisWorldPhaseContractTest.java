package com.tacz.guns.compat.iris;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.*;

/** Phase selection only: these stand-ins are not Iris or a render pass. */
class IrisWorldPhaseContractTest {
    enum Phase { OPAQUE, TRANSLUCENT, SHADOW }
    enum Key {
        HAND_CUTOUT, HAND_TRANSLUCENT, HAND_CUTOUT_GLINT, HAND_TRANSLUCENT_GLINT,
        HAND_CUTOUT_GLINT_DIFFUSE, HAND_TRANSLUCENT_GLINT_DIFFUSE,
        HAND_CUTOUT_GLINT_SPECIAL, HAND_TRANSLUCENT_GLINT_SPECIAL,
        HAND_CUTOUT_GLINT_ARMOR, HAND_TRANSLUCENT_GLINT_ARMOR,
        HAND_CUTOUT_BRIGHT, HAND_WATER_BRIGHT, HAND_CUTOUT_DIFFUSE, HAND_WATER_DIFFUSE,
        HAND_TEXT, HAND_TEXT_TRANSLUCENT, ENTITIES_EYES_TRANS, HAND_FUTURE
    }

    @Test void movesOwnedHandMappingsToTheActualTranslucentPass() {
        assertSame(Key.HAND_TRANSLUCENT, IrisWorldPhase.select(true, Phase.TRANSLUCENT, Key.HAND_CUTOUT));
        assertSame(Key.HAND_WATER_DIFFUSE, IrisWorldPhase.select(true, Phase.TRANSLUCENT, Key.HAND_CUTOUT_DIFFUSE));
        assertSame(Key.HAND_TEXT_TRANSLUCENT, IrisWorldPhase.select(true, Phase.TRANSLUCENT, Key.HAND_TEXT));
        assertSame(Key.HAND_TRANSLUCENT_GLINT, IrisWorldPhase.select(true, Phase.TRANSLUCENT, Key.HAND_CUTOUT_GLINT));
        assertSame(Key.HAND_TRANSLUCENT_GLINT_DIFFUSE, IrisWorldPhase.select(true, Phase.TRANSLUCENT, Key.HAND_CUTOUT_GLINT_DIFFUSE));
        assertSame(Key.HAND_TRANSLUCENT_GLINT_SPECIAL, IrisWorldPhase.select(true, Phase.TRANSLUCENT, Key.HAND_CUTOUT_GLINT_SPECIAL));
        assertSame(Key.HAND_TRANSLUCENT_GLINT_ARMOR, IrisWorldPhase.select(true, Phase.TRANSLUCENT, Key.HAND_CUTOUT_GLINT_ARMOR));
        assertSame(Key.HAND_WATER_BRIGHT, IrisWorldPhase.select(true, Phase.TRANSLUCENT, Key.HAND_CUTOUT_BRIGHT));
    }

    @Test void movesOwnedTranslucentMappingsBackToOpaque() {
        assertSame(Key.HAND_CUTOUT, IrisWorldPhase.select(true, Phase.OPAQUE, Key.HAND_TRANSLUCENT));
        assertSame(Key.HAND_CUTOUT_DIFFUSE, IrisWorldPhase.select(true, Phase.OPAQUE, Key.HAND_WATER_DIFFUSE));
        assertSame(Key.HAND_TEXT, IrisWorldPhase.select(true, Phase.OPAQUE, Key.HAND_TEXT_TRANSLUCENT));
        assertSame(Key.HAND_CUTOUT_GLINT, IrisWorldPhase.select(true, Phase.OPAQUE, Key.HAND_TRANSLUCENT_GLINT));
        assertSame(Key.HAND_CUTOUT_GLINT_DIFFUSE, IrisWorldPhase.select(true, Phase.OPAQUE, Key.HAND_TRANSLUCENT_GLINT_DIFFUSE));
        assertSame(Key.HAND_CUTOUT_GLINT_SPECIAL, IrisWorldPhase.select(true, Phase.OPAQUE, Key.HAND_TRANSLUCENT_GLINT_SPECIAL));
        assertSame(Key.HAND_CUTOUT_GLINT_ARMOR, IrisWorldPhase.select(true, Phase.OPAQUE, Key.HAND_TRANSLUCENT_GLINT_ARMOR));
        assertSame(Key.HAND_CUTOUT_BRIGHT, IrisWorldPhase.select(true, Phase.OPAQUE, Key.HAND_WATER_BRIGHT));
    }

    @Test void leavesOtherModsEmissiveShadowAndUnknownKeysAlone() {
        assertSame(Key.HAND_CUTOUT, IrisWorldPhase.select(false, Phase.TRANSLUCENT, Key.HAND_CUTOUT));
        assertSame(Key.HAND_CUTOUT, IrisWorldPhase.select(true, Phase.SHADOW, Key.HAND_CUTOUT));
        assertSame(Key.ENTITIES_EYES_TRANS, IrisWorldPhase.select(true, Phase.TRANSLUCENT, Key.ENTITIES_EYES_TRANS));
        assertSame(Key.HAND_FUTURE, IrisWorldPhase.select(true, Phase.TRANSLUCENT, Key.HAND_FUTURE));
        assertNull(IrisWorldPhase.select(true, Phase.OPAQUE, null));
        assertSame(Key.HAND_CUTOUT, IrisWorldPhase.select(true, null, Key.HAND_CUTOUT));
    }

    @Test void isIdempotentAndSurvivesMissingCounterpart() {
        assertSame(Key.HAND_TRANSLUCENT, IrisWorldPhase.select(true, Phase.TRANSLUCENT, Key.HAND_TRANSLUCENT));
        assertSame(Key.HAND_CUTOUT, IrisWorldPhase.select(true, Phase.OPAQUE, Key.HAND_CUTOUT));
        assertSame(Partial.HAND_CUTOUT, IrisWorldPhase.select(true, Phase.TRANSLUCENT, Partial.HAND_CUTOUT));
        assertEquals("not-an-enum", IrisWorldPhase.select(true, Phase.OPAQUE, "not-an-enum"));
    }

    @Test void prewarmsTheCounterpartForOwnedMappingsButNotOtherPrograms() {
        record Draw(String pipeline, Object key) {}
        List<Draw> visited = new ArrayList<>();
        BiConsumer<String, Object> wrapped = IrisWorldPhase.withAlternates(
                (pipeline, key) -> visited.add(new Draw(pipeline, key)), "owned"::equals);
        wrapped.accept("owned", Key.HAND_CUTOUT);
        wrapped.accept("owned", Key.HAND_WATER_DIFFUSE);
        wrapped.accept("owned", Key.ENTITIES_EYES_TRANS);
        wrapped.accept("foreign", Key.HAND_CUTOUT);
        wrapped.accept("owned", Partial.HAND_CUTOUT);
        assertEquals(List.of(new Draw("owned", Key.HAND_CUTOUT), new Draw("owned", Key.HAND_TRANSLUCENT),
                new Draw("owned", Key.HAND_WATER_DIFFUSE), new Draw("owned", Key.HAND_CUTOUT_DIFFUSE),
                new Draw("owned", Key.ENTITIES_EYES_TRANS), new Draw("foreign", Key.HAND_CUTOUT),
                new Draw("owned", Partial.HAND_CUTOUT)), visited);
    }

    @Test void prewarmPreservesConsumerFailures() {
        List<Object> visited = new ArrayList<>();
        BiConsumer<String, Object> wrapped = IrisWorldPhase.withAlternates((pipeline, key) -> {
            visited.add(key);
            if (key == Key.HAND_TRANSLUCENT) throw new IllegalStateException("compile failed");
        }, "owned"::equals);
        assertThrows(IllegalStateException.class, () -> wrapped.accept("owned", Key.HAND_CUTOUT));
        assertEquals(List.of(Key.HAND_CUTOUT, Key.HAND_TRANSLUCENT), visited);
    }

    enum Partial { HAND_CUTOUT }
}
