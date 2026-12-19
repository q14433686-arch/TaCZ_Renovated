package me.xjqsh.lrtactical;

import com.tacz.guns.client.renderer.item.AnimateGeoItemRenderer;
import com.tacz.guns.client.renderer.item.BuiltinItemRendererRegistry;
import com.tacz.guns.compat.playeranimator.PlayerAnimatorCompat;
import me.xjqsh.lrtactical.api.LrTacticalAPI;
import me.xjqsh.lrtactical.api.melee.MeleeAction;
import me.xjqsh.lrtactical.client.camera.ScreenShake;
import me.xjqsh.lrtactical.client.network.LrClientPacketHandlers;
import me.xjqsh.lrtactical.client.resource.display.MeleeDisplayInstance;
import me.xjqsh.lrtactical.client.resource.manager.MeleeDisplayManager;
import me.xjqsh.lrtactical.compat.pal.LrPalAnimations;
import me.xjqsh.lrtactical.item.FlashShieldItem;
import me.xjqsh.lrtactical.network.ServerMessageCustomSound;
import me.xjqsh.lrtactical.network.ServerMessageMeleeAnimation;
import me.xjqsh.lrtactical.network.ServerMessageScreenShake;
import me.xjqsh.lrtactical.network.ServerMessageShieldFeedback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Production messages, connection gate and camera shake against isolated loader/game fixtures. */
class LrEffectsPacketContractTest {
    private static final Identifier DISPLAY = Identifier.tryParse("lrtactical:dagger");
    private static final Identifier SOUND = Identifier.tryParse("lrtactical:melee.hit");

    private static final class Context implements IPayloadContext {
        private final Connection source;
        private Runnable task;
        private Context(Connection source) { this.source = source; }
        public Connection connection() { return source; }
        public void enqueueWork(Runnable task) { this.task = task; }
        private void run() { assertNotNull(task); task.run(); }
    }

    private static LocalPlayer connect(Connection source) {
        var mc = Minecraft.getInstance();
        var player = new LocalPlayer();
        var level = new ClientLevel();
        player.currentLevel = level;
        player.connection = new ClientPacketListener(source);
        mc.player = player;
        mc.level = level;
        return player;
    }

    @BeforeEach void setup() {
        ScreenShake.stop();
        PlayerAnimatorCompat.installed = true;
        LrPalAnimations.attacks = 0;
        MeleeDisplayManager.ENTRIES.clear();
        BuiltinItemRendererRegistry.INSTANCE.renderers.clear();
        com.tacz.guns.client.init.ClientSetupEventExtract.onClientResourceReload(
                new net.neoforged.neoforge.client.event.AddClientReloadListenersEvent());
    }

    @AfterEach void cleanup() {
        ScreenShake.stop();
        Minecraft.getInstance().player = null;
        Minecraft.getInstance().level = null;
        PlayerAnimatorCompat.installed = false;
        LrTacticalAPI.predictedDisplay = null;
        MeleeDisplayManager.ENTRIES.clear();
        BuiltinItemRendererRegistry.INSTANCE.renderers.clear();
    }

    private static <T> T roundTrip(StreamCodec<FriendlyByteBuf, T> codec, T value) {
        var buf = new FriendlyByteBuf();
        codec.encode(buf, value);
        return codec.decode(buf);
    }

    @Test void messagesRoundTripTheirFieldsThroughTypedTokenBuffer() {
        Vec3 pos = new Vec3(1.5, -2, 3.25);
        var sound = new ServerMessageCustomSound(ServerMessageCustomSound.Kind.THROWABLE,
                DISPLAY, "death", pos, 16, 0.8f);
        var animation = new ServerMessageMeleeAnimation(42, MeleeAction.RIGHT, 5);
        var shake = new ServerMessageScreenShake(3, 24, 7, pos);
        var shield = new ServerMessageShieldFeedback(ServerMessageShieldFeedback.Kind.DISABLED);
        assertEquals(sound, roundTrip(ServerMessageCustomSound.CODEC, sound));
        assertEquals(animation, roundTrip(ServerMessageMeleeAnimation.CODEC, animation));
        assertEquals(shake, roundTrip(ServerMessageScreenShake.CODEC, shake));
        assertEquals(shield, roundTrip(ServerMessageShieldFeedback.CODEC, shield));
    }

    @Test void soundUsesLocalDisplayAndRejectsQueuedOldConnection() {
        var display = new MeleeDisplayInstance();
        display.sounds = Map.of("attack_left_hit", SOUND);
        MeleeDisplayManager.ENTRIES.put(DISPLAY, display);
        Connection old = new Connection(false);
        connect(old);
        var stale = new Context(old);
        var message = new ServerMessageCustomSound(ServerMessageCustomSound.Kind.MELEE,
                DISPLAY, "attack_left_hit_feedback", Vec3.ZERO, 2, 1);
        ServerMessageCustomSound.handle(message, stale);
        Connection current = new Connection(false);
        LocalPlayer player = connect(current);
        stale.run();
        assertTrue(player.level().sounds.isEmpty());
        var accepted = new Context(current);
        ServerMessageCustomSound.handle(message, accepted);
        accepted.run();
        assertEquals(1, player.level().sounds.size());
        assertEquals(SOUND, player.level().sounds.getFirst().id());
    }

    @Test void malformedSoundValuesDoNotReachPlayback() {
        var display = new MeleeDisplayInstance();
        display.sounds = Map.of("hit", SOUND);
        MeleeDisplayManager.ENTRIES.put(DISPLAY, display);
        Connection source = new Connection(false);
        LocalPlayer player = connect(source);
        LrClientPacketHandlers.onCustomSound(new ServerMessageCustomSound(ServerMessageCustomSound.Kind.MELEE,
                DISPLAY, "hit", Vec3.ZERO, Float.NaN, 1), source);
        LrClientPacketHandlers.onCustomSound(new ServerMessageCustomSound(ServerMessageCustomSound.Kind.MELEE,
                DISPLAY, "hit", new Vec3(Double.POSITIVE_INFINITY, 0, 0), 1, 1), source);
        LrClientPacketHandlers.onCustomSound(new ServerMessageCustomSound(ServerMessageCustomSound.Kind.MELEE,
                DISPLAY, "hit", Vec3.ZERO, 1, -1), source);
        assertTrue(player.level().sounds.isEmpty());
    }

    @Test void thirdPersonAnimationRequiresCurrentConnectionAndRemotePlayer() {
        Connection source = new Connection(false);
        LocalPlayer local = connect(source);
        var remote = new AbstractClientPlayer();
        local.level().addEntity(4, remote);
        local.level().addEntity(5, local);
        var message = new ServerMessageMeleeAnimation(4, MeleeAction.LEFT, 2);
        LrClientPacketHandlers.onMeleeAnimation(message, new Connection(false));
        LrClientPacketHandlers.onMeleeAnimation(new ServerMessageMeleeAnimation(5, MeleeAction.LEFT, 0), source);
        assertEquals(0, LrPalAnimations.attacks);
        LrClientPacketHandlers.onMeleeAnimation(message, source);
        assertEquals(1, LrPalAnimations.attacks);
    }

    @Test void shakeIsBoundToConnectionAndPlayerWorldAndRejectsInvalidValues() {
        Connection old = new Connection(false);
        connect(old);
        var stale = new Context(old);
        ServerMessageScreenShake.handle(new ServerMessageScreenShake(8, 20, 3, Vec3.ZERO), stale);
        Connection current = new Connection(false);
        connect(current);
        stale.run();
        assertFalse(ScreenShake.isActive());
        LrClientPacketHandlers.onScreenShake(new ServerMessageScreenShake(Double.NaN, 20, 3, Vec3.ZERO), current);
        assertFalse(ScreenShake.isActive());
        LrClientPacketHandlers.onScreenShake(new ServerMessageScreenShake(8, 20, 3, Vec3.ZERO), current);
        assertTrue(ScreenShake.isActive());
        Minecraft.getInstance().level = new ClientLevel();
        ScreenShake.onClientTick(Minecraft.getInstance());
        assertFalse(ScreenShake.isActive());
    }

    @Test void shieldFeedbackCannotApplyToReplacementConnectionOrDifferentItem() {
        Connection old = new Connection(false);
        connect(old);
        var stale = new Context(old);
        ServerMessageShieldFeedback.handle(new ServerMessageShieldFeedback(ServerMessageShieldFeedback.Kind.BLOCKED), stale);
        Connection current = new Connection(false);
        LocalPlayer player = connect(current);
        var shield = new FlashShieldItem();
        player.mainHand = new ItemStack(shield, 1);
        var renderer = new AnimateGeoItemRenderer<>();
        BuiltinItemRendererRegistry.INSTANCE.renderers.put(shield, renderer);
        stale.run();
        assertNull(renderer.lastTrigger);
        var accepted = new Context(current);
        ServerMessageShieldFeedback.handle(new ServerMessageShieldFeedback(ServerMessageShieldFeedback.Kind.DISABLED), accepted);
        accepted.run();
        assertEquals("hard_shake", renderer.lastTrigger);
        renderer.lastTrigger = null;
        player.mainHand = ItemStack.EMPTY;
        LrClientPacketHandlers.onShieldFeedback(new ServerMessageShieldFeedback(ServerMessageShieldFeedback.Kind.BLOCKED), current);
        assertNull(renderer.lastTrigger);
    }

    @Test void localSoundPredictionIgnoresOtherPlayer() {
        Connection source = new Connection(false);
        LocalPlayer local = connect(source);
        var display = new MeleeDisplayInstance();
        display.sounds = Map.of("attack_left", SOUND);
        LrTacticalAPI.predictedDisplay = display;
        var other = new AbstractClientPlayer();
        other.currentLevel = local.level();
        LrClientPacketHandlers.playLocalAttackSound(other, MeleeAction.LEFT, Vec3.ZERO);
        assertTrue(local.level().sounds.isEmpty());
        LrClientPacketHandlers.playLocalAttackSound(local, MeleeAction.LEFT, Vec3.ZERO);
        assertEquals(1, local.level().sounds.size());
    }
}
