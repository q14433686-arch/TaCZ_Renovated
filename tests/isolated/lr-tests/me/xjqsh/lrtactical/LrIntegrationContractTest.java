package me.xjqsh.lrtactical;

import com.tacz.guns.client.init.ClientSetupEventExtract;
import me.xjqsh.lrtactical.api.animation.BaseAnimationStateContext;
import me.xjqsh.lrtactical.api.animation.ConsumableAnimationStateContext;
import me.xjqsh.lrtactical.client.init.ModEntitiesRender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import org.junit.jupiter.api.Test;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;
import org.luaj.vm2.lib.jse.JsePlatform;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Actual LR manager and animation contexts, with a synthetic reload graph and player. */
class LrIntegrationContractTest {
    private static Identifier id(String value) { return Identifier.tryParse(value); }

    @Test void realEventHandlerRegistersAllDependenciesAndExactlyOneLrEntrypoint() throws Exception {
        var event = new AddClientReloadListenersEvent();
        ClientSetupEventExtract.onClientResourceReload(event);
        var sources = Set.of(id("tacz:bedrockmodelloader"), id("tacz:bedrockanimationloader"), id("tacz:script_manager"));
        var consumers = Set.of(id("lrtactical:throwable_display"), id("lrtactical:melee_display"), id("lrtactical:consumable_display"), id("lrtactical:shield_display"));
        assertEquals(7, event.registry.size());
        assertEquals(12, event.edges.size());
        for (var source : sources) for (var consumer : consumers)
            assertTrue(event.edges.contains(new AddClientReloadListenersEvent.Edge(source, consumer)), source + " -> " + consumer);
        // The old independent subscriber must not also register the same listener objects.
        String lrEvents = Files.readString(Path.of("src/main/java/me/xjqsh/lrtactical/client/LrClientEvents.java"));
        assertFalse(lrEvents.contains("void onAddClientReloadListeners("));
    }

    @Test void missingTaczPrerequisitesFailRatherThanSilentlyDroppingOrdering() {
        var event = new AddClientReloadListenersEvent();
        assertThrows(IllegalArgumentException.class, () -> ModEntitiesRender.onAddClientReloadListeners(event));
    }

    @Test void consumableLuaSeesSharedContextAndExistingUsingState() {
        assertTrue(BaseAnimationStateContext.class.isAssignableFrom(ConsumableAnimationStateContext.class));
        var mc = Minecraft.getInstance();
        var player = new LocalPlayer();
        player.grounded = true;
        player.crouching = true;
        player.avatar.walk = 3.5f;
        player.input.keyPresses = new AbstractClientPlayer.Keys(true, false, false, false, false);
        mc.player = player;
        mc.camera = player;
        try {
            var context = new ConsumableAnimationStateContext();
            context.setCurrentItem(new ItemStack(new Object(), 7));
            context.setUsing(true);
            context.setUsingTick(4);
            var globals = JsePlatform.standardGlobals();
            globals.set("context", CoerceJavaToLua.coerce(context));
            Varargs result = globals.load("return context:getStackCount(), context:isUsing(), context:getUsingTick(), "
                    + "context:isInputUp(), context:isOnGround(), context:isCrouching(), context:getWalkDist(), context:getPrepareTime()").invoke();
            assertEquals(7, result.arg(1).toint());
            assertEquals(LuaValue.TRUE, result.arg(2));
            assertEquals(4, result.arg(3).toint());
            assertEquals(LuaValue.TRUE, result.arg(4));
            assertEquals(LuaValue.TRUE, result.arg(5));
            assertEquals(LuaValue.TRUE, result.arg(6));
            assertEquals(3.5, result.arg(7).todouble());
            assertEquals(0, result.arg(8).toint());
        } finally {
            mc.player = null;
            mc.camera = null;
        }
    }
}
