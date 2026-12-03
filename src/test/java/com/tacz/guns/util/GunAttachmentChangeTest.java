package com.tacz.guns.util;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(EphemeralTestServerProvider.class)
class GunAttachmentChangeTest {
    // NeoForge's basic JUnit bootstrap does not bind 26.3 item components;
    // asking for the shared ephemeral server loads the required datapacks.
    @BeforeAll static void loadItemComponents(MinecraftServer server) {
        assertNotNull(server);
    }

    @Test void failedCustomInstallDoesNotMutateLiveGunOrAcceptWrongCount() {
        var live = new ItemStack(Items.STONE);
        var part = new ItemStack(Items.DIRT, 2);
        var stored = new AtomicReference<ItemStack>(ItemStack.EMPTY);
        IGun custom = (IGun) Proxy.newProxyInstance(IGun.class.getClassLoader(), new Class<?>[]{IGun.class}, (proxy, method, args) -> {
            if (method.getName().equals("installAttachment")) {
                ((ItemStack) args[0]).set(DataComponents.CUSTOM_NAME, Component.literal("partial"));
                stored.set(((ItemStack) args[1]).copyWithCount(1));
                return null;
            }
            if (method.getName().equals("getAttachment")) return stored.get();
            throw new AssertionError(method.getName());
        });
        assertNull(GunAttachmentChange.stageInstall(custom, live, part, AttachmentType.SCOPE));
        assertNull(live.get(DataComponents.CUSTOM_NAME));
        assertEquals(2, part.getCount());
    }

    @Test void failedCustomUnloadDiscardsItsPartialWrite() {
        var live = new ItemStack(Items.STONE);
        var part = new ItemStack(Items.DIRT);
        IGun custom = (IGun) Proxy.newProxyInstance(IGun.class.getClassLoader(), new Class<?>[]{IGun.class}, (proxy, method, args) -> {
            if (method.getName().equals("unloadAttachment")) {
                ((ItemStack) args[0]).set(DataComponents.CUSTOM_NAME, Component.literal("partial"));
                return null;
            }
            if (method.getName().equals("getAttachment")) return part;
            throw new AssertionError(method.getName());
        });
        assertNull(GunAttachmentChange.stageUnload(custom, live, AttachmentType.SCOPE));
        assertNull(live.get(DataComponents.CUSTOM_NAME));
    }

    @Test void successfulReturnUsesInventoryAndKeepsGunObject() {
        var inventory = new SimpleContainer(2);
        var live = new ItemStack(Items.STONE);
        inventory.setItem(0, live);
        var before = live.copy();
        var candidate = changed(live);
        var part = new ItemStack(Items.DIRT, 2);
        assertTrue(GunAttachmentChange.applyAndReturn(live, before, candidate, part,
                VanillaContainerWrapper.of(inventory), 0, stack -> fail("inventory has room")));
        assertSame(live, inventory.getItem(0));
        assertEquals(Component.literal("candidate"), live.get(DataComponents.CUSTOM_NAME));
        assertEquals(2, inventory.getItem(1).getCount());
        assertTrue(inventory.getItem(1).is(Items.DIRT));
    }

    @Test void rejectedOverflowRollsBackPartialInventoryAndGunPatch() {
        var inventory = new SimpleContainer(2);
        var live = new ItemStack(Items.STONE);
        inventory.setItem(0, live);
        inventory.setItem(1, new ItemStack(Items.DIRT, 63));
        var before = live.copy();
        var part = new ItemStack(Items.DIRT, 5);
        assertFalse(GunAttachmentChange.applyAndReturn(live, before, changed(live), part,
                VanillaContainerWrapper.of(inventory), 0, stack -> {
                    assertEquals(5, stack.getCount());
                    return false;
                }));
        assertTrue(ItemStack.matches(before, live));
        assertEquals(63, inventory.getItem(1).getCount());
    }

    @Test void acceptedOverflowTransfersWholeStackAfterPartialInsertionRollsBack() {
        var inventory = new SimpleContainer(2);
        var live = new ItemStack(Items.STONE);
        inventory.setItem(0, live);
        inventory.setItem(1, new ItemStack(Items.DIRT, 63));
        var before = live.copy();
        assertTrue(GunAttachmentChange.applyAndReturn(live, before, changed(live), new ItemStack(Items.DIRT, 5),
                VanillaContainerWrapper.of(inventory), 0, stack -> {
                    assertEquals(5, stack.getCount());
                    return true;
                }));
        assertEquals(63, inventory.getItem(1).getCount());
        assertEquals(Component.literal("candidate"), live.get(DataComponents.CUSTOM_NAME));
    }

    @Test void throwingOverflowRestoresComponentsAndCount() {
        var inventory = new SimpleContainer(1);
        var live = new ItemStack(Items.STONE);
        inventory.setItem(0, live);
        var before = live.copy();
        assertThrows(IllegalStateException.class, () -> GunAttachmentChange.applyAndReturn(live, before, changed(live),
                new ItemStack(Items.DIRT), VanillaContainerWrapper.of(inventory), 0, stack -> {
                    live.setCount(0);
                    throw new IllegalStateException("listener failure");
                }));
        assertTrue(ItemStack.matches(before, live));
    }

    @Test void malformedOverflowIsRefusedInsteadOfSplittingIntoMultipleEntities() {
        var inventory = new SimpleContainer(1);
        var live = new ItemStack(Items.STONE);
        inventory.setItem(0, live);
        var before = live.copy();
        assertFalse(GunAttachmentChange.applyAndReturn(live, before, changed(live), new ItemStack(Items.DIRT, 65),
                VanillaContainerWrapper.of(inventory), 0, stack -> fail("malformed stack must not spawn")));
        assertTrue(ItemStack.matches(before, live));
    }

    @Test void applyReplacesRatherThanMergesTheComponentPatch() {
        var live = new ItemStack(Items.STONE);
        live.set(DataComponents.CUSTOM_NAME, Component.literal("old"));
        var candidate = live.copy();
        candidate.remove(DataComponents.CUSTOM_NAME);
        GunAttachmentChange.apply(live, candidate);
        assertNull(live.get(DataComponents.CUSTOM_NAME));
    }

    private static ItemStack changed(ItemStack original) {
        var result = original.copy();
        result.set(DataComponents.CUSTOM_NAME, Component.literal("candidate"));
        return result;
    }
}
