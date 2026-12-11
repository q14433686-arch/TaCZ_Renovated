package com.tacz.guns.network.message;

import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.block.entity.AmmoStorageBlockEntity;
import com.tacz.guns.util.AmmoStorageHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.WeakHashMap;

/**
 * Interact-key pickup of one gun-stack of ammo from the aimed storage.
 *
 * <p>NeoForge port notes: Fabric's {@code ServerPlayNetworking.Context} becomes
 * {@link IPayloadContext}; sh1rocu's {@code IEntityPersistentData} mixin tags become a
 * server-thread {@link WeakHashMap} (cooldown + 20t accumulate window are ephemeral by
 * design and never leave the server). Validation, batching math and messaging are
 * verbatim sister semantics.
 */
public record ClientMessageAmmoStorageInteract(BlockPos pos) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ClientMessageAmmoStorageInteract> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tacz", "client_message_ammo_storage_interact"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientMessageAmmoStorageInteract> STREAM_CODEC =
            StreamCodec.of((buf, message) -> encode(message, buf), ClientMessageAmmoStorageInteract::decode);

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static final long PICKUP_COOLDOWN_TICKS = 5L;
    private static final long ACCUMULATE_WINDOW_TICKS = 20L;

    /** Server-thread only: handles are always enqueued to the server worker. */
    private static final WeakHashMap<ServerPlayer, PickupState> PICKUP_STATES = new WeakHashMap<>();

    public static void encode(ClientMessageAmmoStorageInteract message, RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(message.pos);
    }

    public static ClientMessageAmmoStorageInteract decode(RegistryFriendlyByteBuf buf) {
        return new ClientMessageAmmoStorageInteract(buf.readBlockPos());
    }

    public static void handle(ClientMessageAmmoStorageInteract message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)
                    || !player.isAlive() || player.isSpectator()) {
                return;
            }
            long gameTime = player.level().getGameTime();
            PickupState state = PICKUP_STATES.computeIfAbsent(player, p -> new PickupState());
            long lastPickup = state.lastPickup;
            if (lastPickup >= 0 && lastPickup <= gameTime && gameTime - lastPickup < PICKUP_COOLDOWN_TICKS) {
                return;
            }
            if (!player.isWithinBlockInteractionRange(message.pos, 0) || !player.level().hasChunkAt(message.pos)
                    || !(player.pick(player.blockInteractionRange(), 1F, false) instanceof BlockHitResult target)
                    || target.getType() != HitResult.Type.BLOCK || !target.getBlockPos().equals(message.pos)) {
                return;
            }
            ItemStack gunStack = player.getMainHandItem();
            if (!(gunStack.getItem() instanceof IGun gun)) {
                return;
            }
            Identifier ammoId = TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack))
                    .map(index -> index.getGunData().getAmmoId())
                    .orElse(null);
            if (ammoId == null) {
                return;
            }
            BlockEntity blockEntity = player.level().getBlockEntity(message.pos);
            if (!(blockEntity instanceof AmmoStorageBlockEntity storage)) {
                return;
            }
            int amount = AmmoStorageHelper.getStackSize(AmmoStorageHelper.createAmmoStack(ammoId, 1));
            int count = 0;
            for (var stock : storage.getContents()) {
                if (ammoId.equals(AmmoStorageHelper.getAmmoId(stock.sample()))) {
                    count = storage.moveAmmoToInventory(player.getInventory(), 36, stock.sample(), Math.min(amount, stock.sample().getMaxStackSize()));
                    if (count > 0) break;
                }
            }
            state.lastPickup = gameTime;
            if (count == 0) {
                player.sendOverlayMessage(Component.translatable("message.tacz.ammo_storage.no_gun_stock"));
                return;
            }
            int accumulatedCount = getAccumulatedCount(state, player, ammoId, count, gameTime);
            player.sendOverlayMessage(Component.translatable("message.tacz.ammo_storage.picked", AmmoStorageHelper.createAmmoStack(ammoId, 1).getHoverName(), accumulatedCount));
            player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 0.8F, 1.0F);
        });
    }

    private static int getAccumulatedCount(PickupState state, ServerPlayer player, Identifier ammoId, int count, long gameTime) {
        String ammoKey = ammoId.toString();
        long lastAccumulate = state.lastAccumulate;
        String lastAmmoKey = state.lastAmmoKey;
        int accumulated = count;
        if (lastAccumulate >= 0 && lastAccumulate <= gameTime && gameTime - lastAccumulate <= ACCUMULATE_WINDOW_TICKS && ammoKey.equals(lastAmmoKey)) {
            accumulated = (int) Math.min(Integer.MAX_VALUE, (long) count + Math.max(0, state.accumulateCount));
        }
        state.lastAccumulate = gameTime;
        state.lastAmmoKey = ammoKey;
        state.accumulateCount = accumulated;
        return accumulated;
    }

    private static final class PickupState {
        private long lastPickup = -1;
        private long lastAccumulate = -1;
        private String lastAmmoKey = "";
        private int accumulateCount;
    }
}
