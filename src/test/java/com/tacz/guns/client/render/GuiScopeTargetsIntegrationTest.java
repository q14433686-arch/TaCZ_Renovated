package com.tacz.guns.client.render;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Checks the resolved Minecraft/NeoForge client class files, not mixin injection or rendering. */
class GuiScopeTargetsIntegrationTest {
    private record Call(int opcode, String owner, String name, String descriptor) {}
    private record MethodShape(int access, List<Call> calls) {}

    private static MethodShape method(String owner, String name, String descriptor) throws IOException {
        String resource = "/" + owner + ".class";
        try (var input = GuiScopeTargetsIntegrationTest.class.getResourceAsStream(resource)) {
            assertNotNull(input, "missing resolved client class: " + resource);
            MethodShape[] found = {null};
            new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override public MethodVisitor visitMethod(int access, String candidate, String desc,
                                                          String signature, String[] exceptions) {
                    if (!candidate.equals(name) || (descriptor != null && !desc.equals(descriptor))) return null;
                    assertNull(found[0], "ambiguous method: " + owner + "." + name);
                    var calls = new ArrayList<Call>();
                    found[0] = new MethodShape(access, calls);
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override public void visitMethodInsn(int opcode, String targetOwner, String targetName,
                                                              String targetDesc, boolean isInterface) {
                            calls.add(new Call(opcode, targetOwner, targetName, targetDesc));
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            assertNotNull(found[0], "missing target method: " + owner + "." + name + descriptor);
            return found[0];
        }
    }

    private static int callIndex(MethodShape method, String owner, String name) {
        for (int index = 0; index < method.calls().size(); ++index) {
            Call call = method.calls().get(index);
            if (call.owner().equals(owner) && call.name().equals(name)) return index;
        }
        fail("missing call " + owner + "." + name);
        return -1;
    }

    @Test void finalScreenEntrypointDispatchesTheSubclassMethodVirtually() throws IOException {
        String screen = "net/minecraft/client/gui/screens/Screen";
        String descriptor = "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V";
        MethodShape entry = method(screen, "extractRenderStateWithTooltipAndSubtitles", descriptor);
        assertNotEquals(0, entry.access() & Opcodes.ACC_FINAL);
        Call extract = entry.calls().get(callIndex(entry, screen, "extractRenderState"));
        assertEquals(Opcodes.INVOKEVIRTUAL, extract.opcode());
        assertEquals(descriptor, extract.descriptor());
        int virtualCall = callIndex(entry, screen, "extractRenderState");
        assertTrue(callIndex(entry, screen, "extractBackground") < virtualCall);
        assertTrue(virtualCall
                < callIndex(entry, "net/minecraft/client/gui/GuiGraphicsExtractor", "extractDeferredElements"));
    }

    @Test void guiExtractionEnclosesHudAndNeoForgeScreenEvents() throws IOException {
        String gui = "net/minecraft/client/gui/Gui";
        String hooks = "net/neoforged/neoforge/client/ClientHooks";
        String screen = "net/minecraft/client/gui/screens/Screen";
        MethodShape extract = method(gui, "extractRenderState", "(Lnet/minecraft/client/DeltaTracker;ZZ)V");
        assertTrue(callIndex(extract, "net/minecraft/client/gui/Hud", "extractRenderState")
                < callIndex(extract, hooks, "extractScreen"));
        MethodShape screenEvents = method(hooks, "extractScreenInternal",
                "(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V");
        int wrappedScreen = callIndex(screenEvents, screen, "extractRenderStateWithTooltipAndSubtitles");
        assertTrue(callIndex(screenEvents, "net/neoforged/neoforge/client/event/ScreenEvent$Render$Pre", "<init>")
                < wrappedScreen);
        assertTrue(wrappedScreen
                < callIndex(screenEvents, "net/neoforged/neoforge/client/event/ScreenEvent$Render$Post", "<init>"));
    }

    @Test void guiRenderRunsAfterWorldAndContainsBothPreparationPaths() throws IOException {
        String game = "net/minecraft/client/renderer/GameRenderer";
        String gui = "net/minecraft/client/gui/render/GuiRenderer";
        MethodShape frame = method(game, "render", "()V");
        assertTrue(callIndex(frame, game, "renderLevel") < callIndex(frame, gui, "render"));
        MethodShape render = method(gui, "render", "()V");
        assertTrue(callIndex(render, gui, "prepare") < callIndex(render, gui, "draw"));
        MethodShape prepare = method(gui, "prepare", "()V");
        callIndex(prepare, gui, "preparePictureInPicture");
        callIndex(prepare, gui, "prepareItemElements");
    }

    @Test void deferredPipSubmitsAndPreparesEntityFeaturesInsideGuiPreparation() throws IOException {
        String gui = "net/minecraft/client/gui/render/GuiRenderer";
        String pip = "net/minecraft/client/gui/render/pip/PictureInPictureRenderer";
        String entity = "net/minecraft/client/gui/render/pip/GuiEntityRenderer";
        MethodShape prepareState = method(gui, "preparePictureInPictureState", null);
        callIndex(prepareState, pip, "prepare");
        MethodShape pipPrepare = method(pip, "prepare", null);
        assertTrue(callIndex(pipPrepare, pip, "renderToTexture")
                < callIndex(pipPrepare, "net/minecraft/client/renderer/feature/FeatureRenderDispatcher", "prepareFrame"));
        MethodShape entityRender = method(entity, "renderToTexture",
                "(Lnet/minecraft/client/renderer/state/gui/pip/GuiEntityRenderState;"
                        + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V");
        callIndex(entityRender, "net/minecraft/client/renderer/entity/EntityRenderDispatcher", "submit");
    }
}
