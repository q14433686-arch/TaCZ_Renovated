package com.tacz.guns.compat.controllable;

import com.mrcrayfish.controllable.Controllable;
import com.mrcrayfish.controllable.client.binding.ButtonBinding;
import com.mrcrayfish.controllable.client.binding.handlers.OnPressAndReleaseHandler;
import com.mrcrayfish.controllable.client.input.Buttons;
import com.mrcrayfish.controllable.client.input.Controller;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.client.input.*;
import com.tacz.guns.client.resource.pojo.display.gun.ControllableData;
import com.tacz.guns.config.sync.SyncConfig;
import com.tacz.guns.util.InputExtraCheck;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Production facade and controller integration over simulated APIs, players, keys and event bus. */
class ControllableContractTest {
    private static final class Gun implements IGun {}
    private LocalPlayer player;
    private Controller pad;
    private ItemStack gun;

    @BeforeEach void reset() {
        ModList.present = false;
        Controllable.REGISTRY.values.clear(); Controllable.controller = null;
        Controllable.INPUT_HANDLER.activeVirtualBinding = null;
        NeoForge.EVENT_BUS.ticks.clear();
        player = new LocalPlayer(); gun = new ItemStack(new Gun()); player.mainHand = gun;
        Minecraft.getInstance().player = player;
        InputExtraCheck.inGame = true;
        SyncConfig.ENABLE_CRAWL.value = true; SyncConfig.ENABLE_CRAWL_WITHOUT_GUN.value = false;
        TimelessAPI.display = null;
        AimKey.down = false; AimKey.presses = 0; CrawlKey.down = false; CrawlKey.presses = 0; ShootKey.down = false;
        FireSelectKey.presses = InspectKey.presses = InteractKey.presses = MeleeKey.presses = ReloadKey.presses = ZoomKey.presses = 0;
        pad = new Controller();
    }

    private void start() {
        ModList.present = true; Controllable.controller = pad; ControllableCompat.init();
    }

    private ButtonBinding binding(String name) {
        return Controllable.REGISTRY.values.get("key.tacz." + name + ".desc");
    }

    private boolean press(String name) { return ((OnPressAndReleaseHandler) binding(name).handler).press(); }

    @Test void absentModDoesNotResolveTheOptionalImplementation() throws Exception {
        String facadeName = ControllableCompat.class.getName();
        byte[] bytes;
        try (var input = ControllableCompat.class.getResourceAsStream("ControllableCompat.class")) {
            if (input == null) throw new IOException("missing compiled facade");
            bytes = input.readAllBytes();
        }
        var parent = ControllableContractTest.class.getClassLoader();
        var loader = new ClassLoader(parent) {
            @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.equals("com.tacz.guns.compat.controllable.ControllableInner")
                        || name.startsWith("com.mrcrayfish.controllable.")) throw new ClassNotFoundException(name);
                if (!name.equals(facadeName)) return super.loadClass(name, resolve);
                Class<?> loaded = findLoadedClass(name);
                if (loaded == null) loaded = defineClass(name, bytes, 0, bytes.length);
                if (resolve) resolveClass(loaded);
                return loaded;
            }
        };
        Class<?> facade = Class.forName(facadeName, true, loader);
        assertDoesNotThrow(() -> facade.getMethod("init").invoke(null));
        assertDoesNotThrow(() -> facade.getMethod("onGunShoot", ItemStack.class, FireMode.class).invoke(null, gun, FireMode.AUTO));
        assertTrue(Controllable.REGISTRY.values.isEmpty());
        assertTrue(NeoForge.EVENT_BUS.ticks.isEmpty());
    }

    @Test void presentModRegistersBindingsAndOneClientTickListener() {
        start();
        assertEquals(9, Controllable.REGISTRY.values.size());
        assertEquals(1, NeoForge.EVENT_BUS.ticks.size());
        assertEquals(1, binding("aim").context.priority());
        assertEquals(Buttons.LEFT_TRIGGER, binding("aim").getButton());
        assertEquals(Buttons.RIGHT_TRIGGER, binding("shoot").getButton());
        assertEquals(Buttons.LEFT_THUMB_STICK, binding("crawl").getButton());
        assertEquals(Buttons.X, binding("melee").getButton());
        assertEquals(Buttons.X, binding("zoom").getButton());
        assertTrue(binding("interact").isUnbound()); assertTrue(binding("inspect").isUnbound());
    }

    @Test void heldButtonsFollowRebindScreenAndDisconnect() {
        start();
        pad.down.addAll(List.of(Buttons.LEFT_TRIGGER, Buttons.RIGHT_TRIGGER, Buttons.LEFT_THUMB_STICK));
        for (String name : List.of("aim", "shoot", "crawl")) ButtonBinding.setButtonState(binding(name), true);
        NeoForge.EVENT_BUS.tick();
        assertTrue(AimKey.down); assertTrue(ShootKey.down); assertTrue(CrawlKey.down);
        binding("aim").button = -1;
        binding("shoot").button = 30;
        NeoForge.EVENT_BUS.tick();
        assertFalse(AimKey.down); assertFalse(ShootKey.down); assertTrue(CrawlKey.down);
        pad.down.add(30);
        NeoForge.EVENT_BUS.tick(); assertTrue(ShootKey.down);
        InputExtraCheck.inGame = false;
        NeoForge.EVENT_BUS.tick();
        assertFalse(AimKey.down); assertFalse(ShootKey.down); assertFalse(CrawlKey.down);
        InputExtraCheck.inGame = true;
        NeoForge.EVENT_BUS.tick(); assertTrue(ShootKey.down);
        Controllable.controller = null;
        NeoForge.EVENT_BUS.tick();
        assertFalse(AimKey.down); assertFalse(ShootKey.down); assertFalse(CrawlKey.down);
    }

    @Test void physicalButtonsRejectedByBindingArbitrationNeverTriggerHolds() {
        start();
        // Simulate Controllable assigning the three physical buttons to a higher-priority binding.
        // Those buttons are down, but none of our own ButtonBindings has been accepted as pressed.
        pad.down.addAll(List.of(Buttons.LEFT_TRIGGER, Buttons.RIGHT_TRIGGER, Buttons.LEFT_THUMB_STICK));
        NeoForge.EVENT_BUS.tick();
        assertFalse(AimKey.down, "raw trigger bypassed binding arbitration");
        assertFalse(ShootKey.down, "raw trigger bypassed binding arbitration");
        assertFalse(CrawlKey.down, "raw thumbstick bypassed binding arbitration");
        // Once the registry accepts only shoot, the other two must remain suppressed.
        ButtonBinding.setButtonState(binding("shoot"), true);
        NeoForge.EVENT_BUS.tick();
        assertFalse(AimKey.down); assertTrue(ShootKey.down); assertFalse(CrawlKey.down);
    }

    @Test void acceptedVirtualRadialBindingCanHoldWithoutAPhysicalButton() {
        start();
        var shoot = binding("shoot");
        shoot.button = -1; // virtual use is allowed even when the binding is unbound
        assertTrue(((OnPressAndReleaseHandler) shoot.handler).acceptedPress(shoot));
        Controllable.INPUT_HANDLER.activeVirtualBinding = shoot;
        NeoForge.EVENT_BUS.tick();
        assertTrue(ShootKey.down);
        assertFalse(AimKey.down); assertFalse(CrawlKey.down);
        Controllable.INPUT_HANDLER.activeVirtualBinding = null;
        NeoForge.EVENT_BUS.tick();
        assertFalse(ShootKey.down);
    }

    @Test void disconnectAndControllerReplacementDiscardStaleBindingStates() {
        start();
        for (var binding : Controllable.REGISTRY.values.values()) ButtonBinding.setButtonState(binding, true);
        pad.down.addAll(List.of(Buttons.LEFT_TRIGGER, Buttons.RIGHT_TRIGGER, Buttons.LEFT_THUMB_STICK));
        NeoForge.EVENT_BUS.tick(); assertTrue(ShootKey.down);
        Controllable.controller = null;
        NeoForge.EVENT_BUS.tick();
        assertFalse(AimKey.down); assertFalse(ShootKey.down); assertFalse(CrawlKey.down);
        assertTrue(Controllable.REGISTRY.values.values().stream().noneMatch(ButtonBinding::isButtonDown));
        // A new device already holding the same button must not inherit the old press.
        var replacement = new Controller(); replacement.down.add(Buttons.RIGHT_TRIGGER);
        ButtonBinding.setButtonState(binding("shoot"), true); // stale state before the next tick
        Controllable.controller = replacement;
        NeoForge.EVENT_BUS.tick(); assertFalse(ShootKey.down);
        assertFalse(binding("shoot").isButtonDown());
        // The new controller can start shooting after the registry accepts a fresh press.
        ButtonBinding.setButtonState(binding("shoot"), true);
        NeoForge.EVENT_BUS.tick(); assertTrue(ShootKey.down);
    }

    @Test void newDevicePressAcceptedBeforeOurNextTickIsNotDiscarded() {
        start();
        Controllable.controller = null;
        NeoForge.EVENT_BUS.tick();
        var replacement = new Controller();
        replacement.down.add(Buttons.RIGHT_TRIGGER);
        Controllable.controller = replacement;
        var shoot = binding("shoot");
        assertTrue(((OnPressAndReleaseHandler) shoot.handler).acceptedPress(shoot));
        assertTrue(shoot.isButtonDown());
        NeoForge.EVENT_BUS.tick();
        assertTrue(shoot.isButtonDown());
        assertTrue(ShootKey.down);
    }

    @Test void crawlWithoutGunHonoursServerFlagsAndPassengerState() {
        start(); player.mainHand = new ItemStack(new Object()); pad.down.add(Buttons.LEFT_THUMB_STICK);
        ButtonBinding.setButtonState(binding("crawl"), true);
        SyncConfig.ENABLE_CRAWL_WITHOUT_GUN.value = true;
        NeoForge.EVENT_BUS.tick(); assertTrue(CrawlKey.down); assertFalse(AimKey.down); assertFalse(ShootKey.down);
        player.passenger = true; NeoForge.EVENT_BUS.tick(); assertFalse(CrawlKey.down);
        player.passenger = false; SyncConfig.ENABLE_CRAWL.value = false;
        NeoForge.EVENT_BUS.tick(); assertFalse(CrawlKey.down);
        SyncConfig.ENABLE_CRAWL.value = true; player.spectator = true;
        NeoForge.EVENT_BUS.tick(); assertFalse(CrawlKey.down);
    }

    @Test void pressesUseGunAndAimGates() {
        start();
        assertTrue(press("aim")); assertTrue(press("reload"));
        assertTrue(press("melee")); assertFalse(press("zoom"));
        player.aiming = true;
        assertFalse(press("melee")); assertTrue(press("zoom"));
        assertEquals(1, AimKey.presses); assertEquals(1, ReloadKey.presses);
        assertEquals(1, MeleeKey.presses); assertEquals(1, ZoomKey.presses);
        InputExtraCheck.inGame = false;
        assertFalse(press("reload"));
        InputExtraCheck.inGame = true; player.spectator = true;
        assertFalse(press("aim"));
    }

    @Test void gunShotRumbleUsesDisplaySettingsOrFireModeDefault() {
        start(); TimelessAPI.display = new TimelessAPI.Display();
        TimelessAPI.display.values.put(FireMode.AUTO, new ControllableData());
        ControllableCompat.onGunShoot(gun, FireMode.AUTO);
        ControllableCompat.onGunShoot(gun, FireMode.SEMI);
        TimelessAPI.display.values.clear();
        ControllableCompat.onGunShoot(gun, FireMode.AUTO);
        assertEquals(List.of("0.25:0.5:80", "0.25:0.5:100", "0.15:0.25:80"), pad.rumbles);
        ControllableCompat.onGunShoot(new ItemStack(new Object()), FireMode.AUTO);
        TimelessAPI.display = null; ControllableCompat.onGunShoot(gun, FireMode.AUTO);
        Controllable.controller = null; ControllableCompat.onGunShoot(gun, FireMode.AUTO);
        assertEquals(3, pad.rumbles.size());
    }
}
