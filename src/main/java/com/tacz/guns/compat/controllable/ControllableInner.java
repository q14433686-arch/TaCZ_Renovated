package com.tacz.guns.compat.controllable;

import com.mrcrayfish.controllable.Controllable;
import com.mrcrayfish.controllable.client.binding.ButtonBinding;
import com.mrcrayfish.controllable.client.binding.context.InGameContext;
import com.mrcrayfish.controllable.client.binding.handlers.OnPressAndReleaseHandler;
import com.mrcrayfish.controllable.client.input.Buttons;
import com.mrcrayfish.controllable.client.input.Controller;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.client.input.AimKey;
import com.tacz.guns.client.input.CrawlKey;
import com.tacz.guns.client.input.FireSelectKey;
import com.tacz.guns.client.input.InspectKey;
import com.tacz.guns.client.input.InteractKey;
import com.tacz.guns.client.input.MeleeKey;
import com.tacz.guns.client.input.ReloadKey;
import com.tacz.guns.client.input.ShootKey;
import com.tacz.guns.client.input.ZoomKey;
import com.tacz.guns.client.resource.pojo.display.gun.ControllableData;
import com.tacz.guns.config.sync.SyncConfig;
import com.tacz.guns.util.InputExtraCheck;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/** Loaded only on clients that actually have the optional 26.3 NeoForge mod installed. */
public final class ControllableInner {
    private static final InGameContext CONTEXT = new InGameContext(Identifier.parse("tacz:gun_input")) {
        @Override public int priority() { return 1; }
    };

    private static boolean gunActive() {
        var player = Minecraft.getInstance().player;
        return InputExtraCheck.isInGame() && player != null && !player.isSpectator() && IGun.mainHandHoldGun(player);
    }

    private static boolean crawlActive() {
        var player = Minecraft.getInstance().player;
        return InputExtraCheck.isInGame() && player != null && !player.isSpectator() && !player.isPassenger()
                && SyncConfig.ENABLE_CRAWL.get() && (IGun.mainHandHoldGun(player) || SyncConfig.ENABLE_CRAWL_WITHOUT_GUN.get());
    }

    private static ButtonBinding bind(DeviceTracker device, int button, String name, BooleanSupplier active, Runnable press) {
        var binding = new ButtonBinding(button, "key.tacz." + name + ".desc", "key.category.tacz", CONTEXT,
                OnPressAndReleaseHandler.create(ctx -> {
                    // This runs before Controllable marks the accepted binding pressed. Observing
                    // the device here avoids erasing a fresh press at the subsequent client tick.
                    device.observe(ctx.controller());
                    return active.getAsBoolean() ? Optional.of(press) : Optional.empty();
                }, ctx -> active.getAsBoolean()));
        Controllable.getBindingRegistry().register(binding);
        device.bindings.add(binding);
        return binding;
    }

    private static final class DeviceTracker {
        private final List<ButtonBinding> bindings = new ArrayList<>();
        private Controller previous = Controllable.getController();

        private void observe(Controller current) {
            if (current != previous) {
                // Clear stale holds from an unplugged/replaced controller. The input handler can
                // short-circuit on an old pressed state before our callback; see the audit record.
                bindings.forEach(ButtonBinding::resetPressedState);
                previous = current;
            }
        }
    }

    public static void init() {
        var device = new DeviceTracker();
        var aim = bind(device, Buttons.LEFT_TRIGGER, "aim", ControllableInner::gunActive, () -> AimKey.onAimControllerPress(true));
        var shoot = bind(device, Buttons.RIGHT_TRIGGER, "shoot", ControllableInner::gunActive, () -> {});
        var crawl = bind(device, Buttons.LEFT_THUMB_STICK, "crawl", ControllableInner::crawlActive, () -> CrawlKey.onCrawlControllerPress(true));
        bind(device, Buttons.B, "reload", ControllableInner::gunActive, () -> ReloadKey.onReloadControllerPress(true));
        bind(device, Buttons.X, "melee", () -> gunActive() && !aiming(), () -> MeleeKey.onMeleeControllerPress(true));
        bind(device, Buttons.X, "zoom", () -> gunActive() && aiming(), () -> ZoomKey.onZoomControllerPress(true));
        bind(device, Buttons.DPAD_LEFT, "fire_select", ControllableInner::gunActive, () -> FireSelectKey.onFireSelectControllerPress(true));
        bind(device, -1, "interact", ControllableInner::gunActive, () -> InteractKey.onInteractControllerPress(true));
        bind(device, -1, "inspect", ControllableInner::gunActive, () -> InspectKey.onInspectControllerPress(true));
        // Refresh even without a controller: disconnects, GUI transitions and rebinds must clear stale holds.
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> {
            Controller pad = Controllable.getController();
            device.observe(pad);
            boolean active = pad != null && gunActive();
            AimKey.setControllerAimDown(active && heldBinding(pad, aim));
            ShootKey.shootControllerTick(active && heldBinding(pad, shoot));
            CrawlKey.setControllerDown(pad != null && crawlActive() && heldBinding(pad, crawl));
        });
    }

    /** Physical inputs must win arbitration; Controllable can also hold one radial binding virtually. */
    private static boolean heldBinding(Controller pad, ButtonBinding binding) {
        return binding.isButtonDown()
                && (Controllable.getInputHandler().getActiveVirtualBinding() == binding
                    || (!binding.isUnbound() && pad.isButtonPressed(binding.getButton())));
    }

    private static boolean aiming() {
        return IClientPlayerGunOperator.fromLocalPlayer(Minecraft.getInstance().player).isAim();
    }

    public static void rumbleShoot(ItemStack mainHandItem, FireMode fireMode) {
        Controller controller = Controllable.getController();
        if (controller == null) {
            return;
        }
        IGun iGun = IGun.getIGunOrNull(mainHandItem);
        if (iGun == null) {
            return;
        }

        TimelessAPI.getGunDisplay(mainHandItem).ifPresent(index -> {
            EnumMap<FireMode, ControllableData> data = index.getControllableData();
            if (data.containsKey(fireMode)) {
                ControllableData controllableData = data.get(fireMode);
                controller.rumble(controllableData.getLowFrequency(), controllableData.getHighFrequency(),
                        controllableData.getTimeInMs());
            } else if (fireMode == FireMode.AUTO) {
                controller.rumble(0.15F, 0.25F, 80);
            } else {
                controller.rumble(0.25F, 0.5F, 100);
            }
        });
    }

}
