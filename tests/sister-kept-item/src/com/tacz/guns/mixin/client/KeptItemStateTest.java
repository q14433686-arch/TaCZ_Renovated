package com.tacz.guns.mixin.client;

import com.tacz.guns.util.time.ClientGunTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;

/** Exercises production mixin methods as ordinary Java, not a real Mixin application. */
public final class KeptItemStateTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        Minecraft.getInstance().player = new LocalPlayer();
        ClientGunTime.now = 1_000_000;
        ClientGunTime.paused = false;
        ItemInHandRendererMixin renderer = new ItemInHandRendererMixin();
        Field mainHand = ItemInHandRendererMixin.class.getDeclaredField("mainHandItem");
        mainHand.setAccessible(true);
        Object firstGun = new Object(), secondGun = new Object();
        ItemStack vanilla = new ItemStack(new Object(), 0);
        ItemStack old = new ItemStack(firstGun, 1);
        ItemStack oldCopy = new ItemStack(firstGun, 1);
        ItemStack next = new ItemStack(secondGun, 2);

        mainHand.set(renderer, vanilla);
        renderer.clearKeptItem();
        check(renderer.getCurrentItem() == vanilla, "cleanup must not erase an unrelated vanilla hand item");
        renderer.keep(old, 100);
        ClientGunTime.advance(10);
        renderer.keep(oldCopy, 80);
        check(renderer.getCurrentItem() == old, "a shorter same-item keep does not interrupt the active window");
        ClientGunTime.setPaused(true);
        ClientGunTime.advance(5_000);
        check(renderer.getCurrentItem() == old, "put-away window freezes while paused");
        ClientGunTime.setPaused(false);
        ClientGunTime.advance(91);
        check(renderer.getCurrentItem() == old, "after expiry vanilla may still hold the installed old stack");
        renderer.clearKeptItem();
        check(mainHand.get(renderer) == ItemStack.EMPTY, "teardown clears the expired but still-installed old stack");

        renderer.keep(old, 100);
        renderer.keep(next, 200);
        check(renderer.getCurrentItem() == next, "latest different keep takes over the window");
        mainHand.set(renderer, vanilla); // vanilla or a compatible renderer changed the hand since keep()
        renderer.clearKeptItem();
        check(renderer.getCurrentItem() == vanilla, "cleanup preserves a newer vanilla stack");

        renderer.keep(old, 0);
        renderer.getCurrentItem(); // expires the marker while the installed reference remains
        Minecraft.getInstance().player = null;
        renderer.clearKeptItem();
        check(renderer.getCurrentItem() == ItemStack.EMPTY, "disconnect without a player still clears old hand state");
        System.out.println("Production kept-hand methods passed against game and Mixin stubs");
    }
}
