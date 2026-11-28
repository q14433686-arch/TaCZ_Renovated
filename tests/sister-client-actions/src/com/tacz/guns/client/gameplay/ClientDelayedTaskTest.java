package com.tacz.guns.client.gameplay;

import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.client.event.ClientGunTimeLifecycle;
import com.tacz.guns.client.event.RefreshClonePlayerDataEvent;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.util.DelayedTask;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Production clone observer and delayed-task queue against isolated client doubles. */
public final class ClientDelayedTaskTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static final class Operator implements IGunOperator {
        int resets;
        @Override public void initialData() { resets++; }
        @Override public long getSynShootCoolDown() { return 0; }
        @Override public ReloadState getSynReloadState() { return new ReloadState(); }
        @Override public long getSynDrawCoolDown() { return 0; }
        @Override public boolean getSynIsBolting() { return false; }
        @Override public long getSynMeleeCoolDown() { return 0; }
        @Override public float getSynSprintTime() { return 0; }
        @Override public boolean consumesAmmoOrNot() { return true; }
        @Override public boolean needCheckAmmo() { return true; }
        @Override public AttachmentCacheProperty getCacheProperty() { return null; }
    }
    private static LocalPlayer player(Operator operator) {
        LocalPlayer player = new LocalPlayer();
        player.operator = operator;
        player.data = new LocalPlayerDataHolder(player, new ManualScheduler());
        return player;
    }
    private static void ticks(Minecraft mc, int count) {
        for (int i = 0; i < count; i++) RefreshClonePlayerDataEvent.onClientTick(mc);
    }
    public static void main(String[] args) {
        Minecraft mc = Minecraft.getInstance();
        mc.level = new Object();
        Operator first = new Operator(), second = new Operator(), third = new Operator();
        mc.player = player(first);
        ticks(mc, 1);
        int[] fired = {0};
        DelayedTask.add(() -> fired[0]++, 2);
        mc.paused = true;
        ticks(mc, 20);
        mc.player = player(second);
        ticks(mc, 1);
        mc.player = player(third);
        ticks(mc, 20);
        check(fired[0] == 0 && second.resets == 0 && third.resets == 0,
                "paused client ticks never advance queued delay or clone refresh");
        mc.paused = false;
        ticks(mc, 2);
        check(fired[0] == 0, "original delay has two unpaused ticks remaining");
        ticks(mc, 1);
        check(fired[0] == 1, "original delay executes once after resume");
        ticks(mc, 8);
        check(second.resets == 0 && third.resets == 1,
                "two rapid clones only refresh the player still in the captured level");

        Operator fourth = new Operator();
        mc.player = player(fourth);
        ticks(mc, 1); // queue a refresh in the old level
        mc.level = new Object();
        ticks(mc, 11);
        check(fourth.resets == 0, "a deferred refresh cannot touch a replacement level");

        DelayedTask.clear();
        List<String> events = new ArrayList<>();
        DelayedTask.add(() -> {
            events.add("outer");
            DelayedTask.tick(); // nested client tick must not re-run either old task
            DelayedTask.add(() -> events.add("new"), 0);
        }, 0);
        DelayedTask.add(() -> events.add("sibling"), 0);
        DelayedTask.tick();
        check(events.equals(List.of("outer", "sibling")),
                "nested ticks are suppressed and tasks added during a tick wait");
        DelayedTask.tick();
        check(events.equals(List.of("outer", "sibling", "new")), "new work runs on the next tick");

        DelayedTask.clear();
        BooleanSupplier[] reused = new BooleanSupplier[1];
        reused[0] = () -> {
            events.add("teardown");
            ClientGunTimeLifecycle.onWorldCleared(mc);
            DelayedTask.SUPPLIERS.add(reused[0]);
            return true;
        };
        DelayedTask.SUPPLIERS.add(reused[0]);
        DelayedTask.add(() -> events.add("stale"), 0);
        DelayedTask.tick();
        check(ClientGunTimeLifecycle.isWorldEnding(mc) && !events.contains("stale")
                        && DelayedTask.SUPPLIERS.size() == 1 && DelayedTask.SUPPLIERS.getFirst() == reused[0],
                "teardown invalidates the active snapshot without deleting newly queued work");
        DelayedTask.clear();
        System.out.println("Production delayed-task, pause, clone and nested-tick tests passed against stubs");
    }
}
