package com.tacz.guns.compat.iris;

import org.junit.jupiter.api.Test;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Source transformation contract; this does not compile a real shader pack. */
class IrisWorldScopeSourceTest {
    enum Stage { VERTEX, GEOMETRY, FRAGMENT }
    private static final String FRAGMENT = "#version 330\nvoid main() { gl_FragDepth = 0.5; }\n";

    private static Map<Stage, String> stages(String fragment) {
        var map = new EnumMap<Stage, String>(Stage.class);
        map.put(Stage.VERTEX, "vertex unchanged");
        map.put(Stage.FRAGMENT, fragment);
        return map;
    }

    @Test void patchesHandWithoutMutatingTheInputMap() {
        var input = stages(FRAGMENT);
        var result = IrisWorldScopeSource.patch(input, "hand_cutout", false, true);
        assertNotSame(input, result);
        assertEquals(FRAGMENT, input.get(Stage.FRAGMENT));
        assertEquals(input.get(Stage.VERTEX), result.get(Stage.VERTEX));
        String code = result.get(Stage.FRAGMENT);
        assertTrue(code.contains("uniform sampler2D tacz_ScopeMask112;"));
        assertTrue(code.contains("uniform sampler2D tacz_ScopeReticle112;"));
        assertTrue(code.indexOf("uniform sampler2D") < code.indexOf("void main()"));
        assertTrue(code.indexOf("textureSize(tacz_ScopeMask112") > code.indexOf("void main()"));
        assertTrue(code.contains("discard;"));
    }

    @Test void defaultScopeAndExplicitAllAndOff() {
        var input = stages(FRAGMENT);
        assertSame(input, IrisWorldScopeSource.patch(input, "terrain_solid", false, true));
        assertNotSame(input, IrisWorldScopeSource.patch(input, "terrain_solid", true, true));
        assertNotSame(input, IrisWorldScopeSource.patch(input, "entities_eyes_trans", false, true));
        assertSame(input, IrisWorldScopeSource.patch(input, "hand_cutout", true, false));
        assertSame(input, IrisWorldScopeSource.patch(input, null, true, true));
    }

    @Test void ignoresCommentsPrototypesAndPreprocessorLines() {
        String source = "#version 330\n#pragma optimize(on)\n#line 14\n"
                + "// void main() { fake }\nvoid main();\n/* void main(){} */\n"
                + "void /* comment */ main(void) { gl_FragDepth = 1.0; }\n";
        String out = IrisWorldScopeSource.patch(stages(source), "hand_cutout", false, true).get(Stage.FRAGMENT);
        assertTrue(out.contains("uniform sampler2D tacz_ScopeMask112;"));
        assertTrue(out.indexOf("uniform sampler2D") > out.indexOf("void main();"));
        assertTrue(out.indexOf("uniform sampler2D") < out.indexOf("void /* comment */ main(void)"));
    }

    @Test void refusesAmbiguousConditionalOrMissingEntrypoints() {
        for (String source : new String[]{"#version 330\nvoid helper() {}",
                "void main() {}\nvoid main(void) {}", "#if TEST\nvoid main() {}\n#endif\n",
                "void helper() { /* unterminated"}) {
            var input = stages(source);
            assertSame(input, IrisWorldScopeSource.patch(input, "hand_cutout", false, true), source);
        }
    }

    @Test void refusesConflictsInAnyStageIncludingAComment() {
        for (Stage stage : new Stage[]{Stage.VERTEX, Stage.GEOMETRY}) {
            for (String name : new String[]{IrisWorldScopeSource.MASK, IrisWorldScopeSource.RETICLE}) {
                var input = stages(FRAGMENT);
                input.put(stage, "// existing reference: " + name + "\nvoid main() {}\n");
                assertSame(input, IrisWorldScopeSource.patch(input, "hand_cutout", false, true), stage + ": " + name);
            }
        }
        var nullable = stages(FRAGMENT);
        nullable.put(Stage.GEOMETRY, null);
        assertNotSame(nullable, IrisWorldScopeSource.patch(nullable, "hand_cutout", false, true));
    }

    @Test void refusesUnexpandedMacrosAndUnrecognizedDirectives() {
        for (String directive : new String[]{"#define texture fake", "#undef textureSize", "#if 1\n#endif",
                "#unknown something", "/* comment */ #define texture fake"}) {
            var input = stages("#version 330\n" + directive + "\nvoid main() {}\n");
            assertSame(input, IrisWorldScopeSource.patch(input, "hand_cutout", false, true), directive);
        }
        var splicedComment = stages("#version 330\n// continued comment \\\nvoid main() {}\n");
        assertSame(splicedComment, IrisWorldScopeSource.patch(splicedComment, "hand_cutout", false, true));
    }

    @Test void isIdempotentAndFailsClosedOnNameCollision() {
        var input = stages(FRAGMENT);
        var once = IrisWorldScopeSource.patch(input, "hand_cutout", false, true);
        assertSame(once, IrisWorldScopeSource.patch(once, "hand_cutout", false, true));
        var collision = stages("uniform sampler2D tacz_ScopeReticle112;\nvoid main() {}\n");
        assertSame(collision, IrisWorldScopeSource.patch(collision, "hand_cutout", false, true));
        var vertexOnly = Map.of(Stage.VERTEX, "v");
        assertSame(vertexOnly, IrisWorldScopeSource.patch(vertexOnly, "hand_cutout", false, true));
    }
}
