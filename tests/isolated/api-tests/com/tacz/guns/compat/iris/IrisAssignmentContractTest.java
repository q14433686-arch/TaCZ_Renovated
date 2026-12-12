package com.tacz.guns.compat.iris;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.api.v0.IrisProgram;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IrisAssignmentContractTest {
    @BeforeEach void reset() {
        ModList.irisLoaded = true;
        IrisApi.INSTANCE.failAssignment = false;
        IrisApi.INSTANCE.assignments.clear();
    }

    @Test void successfulHandAssignmentIsOwnedAndDeduplicated() {
        var p = new RenderPipeline();
        assertTrue(IrisCompat.assignScopePipelineToHand(p, "scope"));
        assertTrue(IrisCompat.ownsHandAssignment(p));
        assertTrue(IrisCompat.assignScopePipelineToHand(p, "scope"));
        assertEquals(IrisProgram.HAND, IrisApi.INSTANCE.assignments.get(p));
    }

    @Test void conflictsNeverPretendAChangedAssignmentSucceeded() {
        var p = new RenderPipeline();
        assertTrue(IrisCompat.assignPipelineToIris(p, "HAND", "scope"));
        assertFalse(IrisCompat.assignPipelineToIris(p, "ENTITIES", "scope"));
        assertTrue(IrisCompat.ownsHandAssignment(p));
        assertEquals(IrisProgram.HAND, IrisApi.INSTANCE.assignments.get(p));
    }

    @Test void foreignOrFailedAssignmentIsNotOwned() {
        var p = new RenderPipeline();
        IrisApi.INSTANCE.assignments.put(p, IrisProgram.ENTITIES);
        assertFalse(IrisCompat.assignScopePipelineToHand(p, "foreign"));
        assertFalse(IrisCompat.ownsHandAssignment(p));
        assertEquals(IrisProgram.ENTITIES, IrisApi.INSTANCE.assignments.get(p));
    }

    @Test void worldAndEmissiveMappingsRemainDistinct() {
        var hand = new RenderPipeline(); var litWorld = new RenderPipeline(); var glowing = new RenderPipeline();
        IrisCompat.assignEntityPipeline(hand, true, false);
        IrisCompat.assignEntityPipeline(litWorld, false, false);
        IrisCompat.assignEmissivePipeline(glowing);
        assertTrue(IrisCompat.ownsHandAssignment(hand));
        assertFalse(IrisCompat.ownsHandAssignment(litWorld));
        assertFalse(IrisCompat.ownsHandAssignment(glowing));
        assertEquals(IrisProgram.ENTITIES, IrisApi.INSTANCE.assignments.get(litWorld));
        assertEquals(IrisProgram.EMISSIVE_ENTITIES, IrisApi.INSTANCE.assignments.get(glowing));
    }

    @Test void absentIrisDoesNotCreateOwnership() {
        ModList.irisLoaded = false;
        var p = new RenderPipeline();
        assertFalse(IrisCompat.assignScopePipelineToHand(p, "absent"));
        assertFalse(IrisCompat.ownsHandAssignment(p));
    }
}
