package com.tacz.guns.client.event;

import com.tacz.guns.GunMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.minecraft.client.Minecraft;

/**
 * CI-only boot smoke for the 26.3-style headless client CI (see docs/ci/client-smoke.yml).
 *
 * <p>Gated on the TACZ_SMOKE environment variable. A normal user launch never sets it and this
 * runner never runs. It verifies that the game boots, the mod loads, the client setup completes
 * and the renderer produces frames, then logs PORT_SMOKE_CLIENT markers that CI can grep.
 *
 * <p>Scope is deliberately honest: boot smoke only. It does NOT join a world, neither does it
 * prove world join, held-gun rendering, particles, scopes or physics. Those require the 26.3-style
 * Fabric client gametest harness, which this NeoForge line does not ship; see the smoke CI record
 * for the exact boundary. Do not read this file as a gameplay PASS.
 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class ClientSmokeRunner {
    private static final boolean ENABLED = System.getenv("TACZ_SMOKE") != null;
    private static volatile boolean done;

    private ClientSmokeRunner() {
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        if (!ENABLED) return;
        try {
            GunMod.LOGGER.info("PORT_SMOKE_CLIENT: client setup entered");
        } catch (Throwable ignored) {
            // Logging must never fail the run; the boot marker is best-effort.
        }
    }

    @SubscribeEvent
    static void onRenderFramePre(RenderFrameEvent.Pre event) {
        if (!ENABLED || done) return;
        done = true;
        try {
            Minecraft mc = Minecraft.getInstance();
            var screen = mc.gui.screen();
            String screenName = screen == null ? "none" : screen.getClass().getSimpleName();
            GunMod.LOGGER.info("PORT_SMOKE_CLIENT: frame tick (screen={}, level={})", screenName, mc.level == null ? "none" : "present");
            GunMod.LOGGER.info("PORT_SMOKE_CLIENT: complete");
        } catch (Throwable ignored) {
            // Best-effort only; failure to log must never crash the game.
        }
    }
}
