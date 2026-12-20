package com.tacz.guns.client.gameplay;

import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.client.input.GunInputHandler;
import com.tacz.guns.client.input.ReloadKey;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.config.client.KeyConfig;
import com.tacz.guns.network.message.ClientMessagePlayerUnloadGun;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.util.InputExtraCheck;
import com.tacz.guns.util.time.ClientGunTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.lwjgl.glfw.GLFW;

/** Production client unload and keyboard/mouse routing with game/loader doubles. */
public final class ClientUnloadTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static final class Listener implements ICommonPacketListener {
        boolean supported=true;
        @Override public boolean hasChannel(Object type){return supported && type==ClientMessagePlayerUnloadGun.TYPE;}
    }
    private static final class Operator implements IGunOperator {
        long shoot, draw, melee; boolean bolt, aim; float sprint, aiming;
        final ReloadState reload=new ReloadState();
        public long getSynShootCoolDown(){return shoot;} public ReloadState getSynReloadState(){return reload;}
        public long getSynDrawCoolDown(){return draw;} public boolean getSynIsBolting(){return bolt;}
        public long getSynMeleeCoolDown(){return melee;} public float getSynSprintTime(){return sprint;}
        public boolean getSynIsAiming(){return aim;} public float getSynAimingProgress(){return aiming;}
        public boolean consumesAmmoOrNot(){return true;} public boolean needCheckAmmo(){return true;}
        public AttachmentCacheProperty getCacheProperty(){return null;}
    }
    private static final class Gun extends AbstractGunItem {
        int ammo=3; boolean chamber=true, inventory;
        public Identifier getGunId(ItemStack stack){return new Identifier("fixture:gun");}
        public Identifier getGunDisplayId(ItemStack stack){return new Identifier("fixture:display");}
        public FireMode getFireMode(ItemStack stack){return FireMode.SEMI;}
        public boolean hasBulletInBarrel(ItemStack stack){return chamber;}
        public boolean useInventoryAmmo(ItemStack stack){return inventory;}
        public boolean useDummyAmmo(ItemStack stack){return false;}
        public int getDummyAmmoAmount(ItemStack stack){return 0;}
        public boolean hasInventoryAmmo(LocalPlayer p,ItemStack stack,boolean check){return false;}
        public int getCurrentAmmoCount(ItemStack stack){return ammo;}
        public boolean isOverheatLocked(ItemStack stack){return false;}
        public boolean canReload(LocalPlayer p,ItemStack stack){return true;}
    }
    private static final class Case {
        final Minecraft mc=Minecraft.getInstance(); final LocalPlayer player=new LocalPlayer();
        final LocalPlayerDataHolder data=new LocalPlayerDataHolder(player,new ManualScheduler());
        final Operator operator=new Operator(); final Listener listener=new Listener();
        final Gun gun=new Gun(); final ItemStack stack=new ItemStack(gun);
        final LocalPlayerUnload unload=new LocalPlayerUnload(data,player);
        Case(){
            mc.player=player; mc.level=new Object(); mc.connection=listener; mc.paused=false; mc.gameMode=new Minecraft.GameMode();
            player.data=data; player.operator=operator; player.inventory.slots[0]=stack;
            ClientGunTime.now=1_000_000; ClientGunTime.paused=false;
            TimelessAPI.data=new GunData(); TimelessAPI.data.bolt=Bolt.CLOSED_BOLT;
            TimelessAPI.noDisplay=false; TimelessAPI.noCommonIndex=false; TimelessAPI.display=new GunDisplayInstance();
            ClientPacketDistributor.SENT.clear(); InputExtraCheck.inGame=true; KeyConfig.AUTO_RELOAD.value=true;
            ReloadKey.RELOAD_KEY.setBinding(InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_R);
            GunInputHandler.UNLOAD_KEY.setBinding(InputConstants.Type.KEYSYM,-1);
        }
        void tick(){ReloadKey.autoReload(new PlayerTickEvent.Pre(player));}
        private void holdAlt(int mods){InputConstants.HELD.clear(); if((mods&GLFW.GLFW_MOD_ALT)!=0) InputConstants.HELD.add(GLFW.GLFW_KEY_LEFT_ALT);}
        void key(int key,int mods){holdAlt(mods); GunInputHandler.onKey(new InputEvent.Key(key,0,mods,GLFW.GLFW_PRESS)); InputConstants.HELD.clear();}
        void mouse(int button,int mods){holdAlt(mods); GunInputHandler.onMouseButtonPost(new InputEvent.MouseButton.Post(button,mods,GLFW.GLFW_PRESS)); InputConstants.HELD.clear();}
    }
    public static void main(String[] args){
        Case unavailable=new Case(); unavailable.listener.supported=false; unavailable.unload.unloadAmmo();
        check(unavailable.player.messages.contains("message.tacz.unload.server_unsupported")
                        && ClientPacketDistributor.SENT.isEmpty() && !unavailable.data.autoReloadSuppressed,
                "old server without optional channel is not sent a payload");

        Case ok=new Case(); ok.unload.unloadAmmo();
        check(ClientPacketDistributor.SENT.size()==1 && ClientPacketDistributor.SENT.get(0) instanceof ClientMessagePlayerUnloadGun message
                        && message.slot==0 && message.gunId.equals(new Identifier("fixture:gun"))
                        && ok.data.isTimedStateLocked() && ok.data.autoReloadSuppressed && ok.mc.gameMode.ensures==1
                        && "inspect_break_out".equals(TimelessAPI.display.machine.lastInput),
                "valid unload sends selected slot and gun ID, stops inspect and starts a timed local lock");
        ok.gun.ammo=0; ok.gun.chamber=false; ok.tick();
        check(ok.player.reloadCalls==0, "auto reload cannot immediately undo the requested unload");
        ClientGunTime.advance(249); ok.data.tickStateLock();
        check(ok.data.isTimedStateLocked(), "instant action remains locked for the first 249ms");
        ClientGunTime.advance(1); ok.data.tickStateLock();
        check(!ok.data.clientStateLock && ok.data.autoReloadSuppressed, "timed lock expires without lifting auto-reload suppression");
        ok.tick(); check(ok.player.reloadCalls==0, "suppression survives lock expiry");
        ok.key(GLFW.GLFW_KEY_R,0);
        check(ok.player.reloadCalls==1 && !ok.data.autoReloadSuppressed, "manual reload releases suppression");
        ok.tick(); check(ok.player.reloadCalls==2, "auto reload can run again after manual input");
        ok.data.autoReloadSuppressed=true; ok.data.reset();
        check(!ok.data.autoReloadSuppressed, "holder reset clears suppression");
        Case switched=new Case(); switched.data.autoReloadSuppressed=true;
        new LocalPlayerDraw(switched.data,switched.player).draw(ItemStack.EMPTY);
        check(!switched.data.autoReloadSuppressed, "the production draw path clears suppression on a gun change");

        Case alt=new Case(); alt.listener.supported=false; alt.key(GLFW.GLFW_KEY_R,GLFW.GLFW_MOD_ALT);
        check(alt.player.unloadCalls==1 && alt.player.reloadCalls==0 && ClientPacketDistributor.SENT.isEmpty(),
                "Alt+reload routes to unload only, even when the server rejects support");
        Case dedicated=new Case(); GunInputHandler.UNLOAD_KEY.setBinding(InputConstants.Type.KEYSYM,75); dedicated.key(75,0);
        check(dedicated.player.unloadCalls==1 && dedicated.player.reloadCalls==0 && ClientPacketDistributor.SENT.size()==1,
                "dedicated keyboard binding triggers unload");
        Case mouse=new Case(); ReloadKey.RELOAD_KEY.setBinding(InputConstants.Type.MOUSE,4); mouse.mouse(4,GLFW.GLFW_MOD_ALT);
        check(mouse.player.unloadCalls==1 && mouse.player.reloadCalls==0 && ClientPacketDistributor.SENT.size()==1,
                "Alt plus a mouse-bound reload triggers unload");
        Case mouseDedicated=new Case(); GunInputHandler.UNLOAD_KEY.setBinding(InputConstants.Type.MOUSE,5); mouseDedicated.mouse(5,0);
        check(mouseDedicated.player.unloadCalls==1 && ClientPacketDistributor.SENT.size()==1,
                "dedicated mouse binding triggers unload");
        Case unbound=new Case(); unbound.key(65,GLFW.GLFW_MOD_ALT);
        check(unbound.player.unloadCalls==0 && unbound.player.reloadCalls==0, "Alt alone does not hijack other keys");

        Case blocked=new Case();
        blocked.player.alive=false; blocked.unload.unloadAmmo(); blocked.player.alive=true;
        blocked.player.spectator=true; blocked.unload.unloadAmmo(); blocked.player.spectator=false;
        blocked.data.clientStateLock=true; blocked.unload.unloadAmmo(); blocked.data.clientStateLock=false;
        blocked.data.isCharging=true; blocked.unload.unloadAmmo(); blocked.data.isCharging=false;
        blocked.data.isBolting=true; blocked.unload.unloadAmmo(); blocked.data.isBolting=false;
        blocked.data.clientBoltStarting=true; blocked.unload.unloadAmmo(); blocked.data.clientBoltStarting=false;
        blocked.data.clientReloadStarting=true; blocked.unload.unloadAmmo(); blocked.data.clientReloadStarting=false;
        blocked.data.isShootRecorded=false; blocked.unload.unloadAmmo(); blocked.data.isShootRecorded=true;
        blocked.data.clientIsAiming=true; blocked.unload.unloadAmmo(); blocked.data.clientIsAiming=false;
        blocked.data.clientAimingProgress=.1f; blocked.unload.unloadAmmo(); blocked.data.clientAimingProgress=0;
        blocked.player.sprinting=true; blocked.unload.unloadAmmo(); blocked.player.sprinting=false;
        blocked.operator.reload.reloading=true; blocked.unload.unloadAmmo(); blocked.operator.reload.reloading=false;
        blocked.operator.bolt=true; blocked.unload.unloadAmmo(); blocked.operator.bolt=false;
        blocked.operator.shoot=1; blocked.unload.unloadAmmo(); blocked.operator.shoot=0;
        blocked.operator.draw=1; blocked.unload.unloadAmmo(); blocked.operator.draw=0;
        blocked.operator.melee=1; blocked.unload.unloadAmmo(); blocked.operator.melee=0;
        blocked.operator.sprint=.1f; blocked.unload.unloadAmmo(); blocked.operator.sprint=0;
        blocked.operator.aim=true; blocked.unload.unloadAmmo(); blocked.operator.aim=false;
        blocked.operator.aiming=.1f; blocked.unload.unloadAmmo(); blocked.operator.aiming=0;
        blocked.player.shootCooldown=1; blocked.unload.unloadAmmo(); blocked.player.shootCooldown=0;
        check(ClientPacketDistributor.SENT.isEmpty() && blocked.player.messages.size()==20,
                "all local and synchronized busy states reject without sending");
        blocked.unload.unloadAmmo(); check(ClientPacketDistributor.SENT.size()==1, "unblocked state works");

        Case policy=new Case(); TimelessAPI.data.unloadAllowed=false; policy.unload.unloadAmmo();
        check(policy.player.messages.contains("message.tacz.unload.unsupported"), "client respects synced script/feed capability");
        TimelessAPI.data.unloadAllowed=true; policy.gun.inventory=true; policy.unload.unloadAmmo();
        check(policy.player.messages.size()==2 && ClientPacketDistributor.SENT.isEmpty(), "direct feed is locally blocked");
        policy.gun.inventory=false; policy.gun.ammo=0; policy.gun.chamber=true; TimelessAPI.data.bolt=Bolt.OPEN_BOLT;
        policy.unload.unloadAmmo(); check(policy.player.messages.contains("message.tacz.unload.no_ammo"), "open-bolt chamber bit is ignored");
        TimelessAPI.noCommonIndex=true; policy.unload.unloadAmmo();
        check(policy.player.messages.contains("message.tacz.unload.cannot"), "missing index fails closed");

        Case tick=new Case(); tick.gun.ammo=0; tick.gun.chamber=false;
        ReloadKey.autoReload(new PlayerTickEvent.Pre(new LocalPlayer()));
        check(tick.player.reloadCalls==0, "another player's tick cannot trigger the local player's auto reload");
        tick.tick(); check(tick.player.reloadCalls==1, "empty local gun still auto reloads");
        tick.gun.ammo=Integer.MAX_VALUE; tick.gun.chamber=true; tick.tick();
        check(tick.player.reloadCalls==1, "loaded count cannot overflow into an auto reload");
        tick.gun.inventory=true; check(!ReloadKey.onReloadControllerPress(true), "controller respects direct-feed restriction");
        System.out.println("Production client unload, timed lock, auto-reload and key routing passed against stubs");
    }
}
