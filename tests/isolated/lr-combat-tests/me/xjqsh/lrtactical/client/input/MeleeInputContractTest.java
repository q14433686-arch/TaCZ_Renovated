package me.xjqsh.lrtactical.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.guns.client.input.InteractKey;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.util.InputExtraCheck;
import me.xjqsh.lrtactical.api.item.IMeleeWeapon;
import me.xjqsh.lrtactical.api.melee.MeleeAction;
import me.xjqsh.lrtactical.capability.CombatProperties;
import me.xjqsh.lrtactical.init.ModCapabilities;
import me.xjqsh.lrtactical.item.melee.CombatData;
import me.xjqsh.lrtactical.network.ClientMessagePrepareMeleeAttack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Objects;
import static org.junit.jupiter.api.Assertions.*;

/** Actual MeleeAttackKeys and CombatProperties; input, renderer, network and player are fixtures. */
class MeleeInputContractTest {
    private static final class Weapon implements IMeleeWeapon {
        int cooldown=4;
        public Identifier getId(ItemStack stack){return new Identifier(stack.id);}
        public void setId(ItemStack stack,Identifier id){}
        public boolean isSame(ItemStack a,ItemStack b){return a.getItem()==b.getItem() && Objects.equals(a.id,b.id);}
        public int getDrawTime(ItemStack stack){return 0;} public int getPutAwayTime(ItemStack stack){return 0;}
        public boolean canAttack(Player player,ItemStack stack,MeleeAction action){return true;}
        public int getAttackCoolDown(ItemStack stack,MeleeAction action,int combo){return cooldown;}
        public int getAttackDelay(ItemStack stack,MeleeAction action,int combo){return 0;}
        public CombatData.MeleeMovement getAttackMovement(ItemStack stack,MeleeAction action,int combo){return null;}
        public boolean canSprintingAttack(){return true;}
        public int performAttack(ServerPlayer player,ItemStack stack,MeleeAction action,Vec3 origin,Vec3 direction,int combo){return 0;}
    }
    private Minecraft mc; private LocalPlayer player; private Weapon weapon; private CombatProperties combat;
    private static void mouse(int button,int action){MeleeAttackKeys.onMousePress(new InputEvent.MouseButton.Post(button,action));}
    private static void releaseMouse(int button){MeleeAttackKeys.onMouseButtonPre(new InputEvent.MouseButton.Pre(button,InputConstants.RELEASE));}
    private static void key(int code,int action){MeleeAttackKeys.onKeyboard(new InputEvent.Key(code,action));}
    private long count(MeleeAction action){return NetworkHandler.MESSAGES.stream().filter(ClientMessagePrepareMeleeAttack.class::isInstance)
            .map(ClientMessagePrepareMeleeAttack.class::cast).filter(m->m.action()==action).count();}
    @BeforeEach void setup(){
        mc=Minecraft.getInstance(); mc.player=null; InputExtraCheck.active=true; MeleeAttackKeys.onClientTick(mc);
        ModCapabilities.clear(); NetworkHandler.MESSAGES.clear();
        mc.options.keyAttack.bind(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_LEFT)); mc.options.keyAttack.unbound=false;
        mc.options.keyUse.bind(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_RIGHT)); mc.options.keyUse.unbound=false;
        InteractKey.INTERACT_KEY.bind(InputConstants.Type.KEYBOARD.getOrCreate(44));
        InteractKey.INTERACT_KEY.down=false; InteractKey.INTERACT_KEY.unbound=false; InteractKey.dispatching=false;
        mc.gameMode=new Minecraft.GameMode(); player=new LocalPlayer(); weapon=new Weapon();
        player.hand=new ItemStack(weapon,"first"); mc.player=player;
        combat=ModCapabilities.combatProperties(player); combat.tick();
    }
    @Test void defaultMouseButtonsSendOnceAndCarrySlotFirst(){
        mouse(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.PRESS); assertEquals(1,count(MeleeAction.LEFT));
        assertEquals(1,mc.gameMode.carried); assertEquals(1,player.swings);
        releaseMouse(InputConstants.MOUSE_BUTTON_LEFT); combat.setCoolDownTick(0);
        mouse(InputConstants.MOUSE_BUTTON_RIGHT,InputConstants.PRESS); assertEquals(1,count(MeleeAction.RIGHT));
    }
    @Test void keyboardRebindRoutesEdgesAndOldMouseButtonsDoNothing(){
        mc.options.keyAttack.bind(InputConstants.Type.KEYBOARD.getOrCreate(65));
        mc.options.keyUse.bind(InputConstants.Type.KEYBOARD.getOrCreate(66));
        mouse(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.PRESS); mouse(InputConstants.MOUSE_BUTTON_RIGHT,InputConstants.PRESS); assertTrue(NetworkHandler.MESSAGES.isEmpty());
        key(65,InputConstants.PRESS); key(65,InputConstants.RELEASE); assertEquals(1,count(MeleeAction.LEFT));
        combat.setCoolDownTick(0); key(66,InputConstants.PRESS); assertEquals(1,count(MeleeAction.RIGHT));
    }
    @Test void nonDefaultMouseBindingsAreRespected(){
        mc.options.keyAttack.bind(InputConstants.Type.MOUSE.getOrCreate(4));
        mouse(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.PRESS); assertTrue(NetworkHandler.MESSAGES.isEmpty());
        mouse(4,InputConstants.PRESS); assertEquals(1,count(MeleeAction.LEFT));
    }
    @Test void sdlMiddleButtonAndKeyboardRepeatDoNotCreateAttacks(){
        mouse(InputConstants.MOUSE_BUTTON_MIDDLE,InputConstants.PRESS);
        mc.options.keyAttack.bind(InputConstants.Type.KEYBOARD.getOrCreate(65));
        key(65,InputConstants.REPEAT);
        assertTrue(NetworkHandler.MESSAGES.isEmpty());
        key(65,InputConstants.PRESS); assertEquals(1,count(MeleeAction.LEFT));
        key(65,InputConstants.REPEAT); assertEquals(1,count(MeleeAction.LEFT));
    }
    @Test void attackMappingWinsWhenAttackAndUseShareOneKey(){
        mc.options.keyUse.bind(mc.options.keyAttack.getKey()); mouse(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.PRESS);
        assertEquals(1,count(MeleeAction.LEFT)); assertEquals(0,count(MeleeAction.RIGHT));
    }
    @Test void matchingInteractBindingWinsEvenBeforeItsDownStateUpdates(){
        InteractKey.INTERACT_KEY.bind(mc.options.keyAttack.getKey());
        mouse(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.PRESS); MeleeAttackKeys.onClientTick(mc);
        assertTrue(NetworkHandler.MESSAGES.isEmpty());
        InteractKey.INTERACT_KEY.bind(mc.options.keyUse.getKey()); mouse(InputConstants.MOUSE_BUTTON_RIGHT,InputConstants.PRESS);
        assertTrue(NetworkHandler.MESSAGES.isEmpty());
    }
    @Test void interactionHeldAndSyntheticUseDiscardQueuedAttack(){
        mouse(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.PRESS); releaseMouse(InputConstants.MOUSE_BUTTON_LEFT); combat.setCoolDownTick(2); mouse(InputConstants.MOUSE_BUTTON_RIGHT,InputConstants.PRESS);
        InteractKey.INTERACT_KEY.down=true; combat.setCoolDownTick(0); MeleeAttackKeys.onClientTick(mc);
        InteractKey.INTERACT_KEY.down=false; MeleeAttackKeys.onClientTick(mc); assertEquals(0,count(MeleeAction.RIGHT));
        InteractKey.dispatching=true; mouse(InputConstants.MOUSE_BUTTON_RIGHT,InputConstants.PRESS); assertEquals(0,count(MeleeAction.RIGHT));
    }
    @Test void queuedClickFiresOnlyOnceAndOnlyNearCooldownEnd(){
        combat.setCoolDownTick(4); mouse(InputConstants.MOUSE_BUTTON_RIGHT,InputConstants.PRESS); combat.setCoolDownTick(0); MeleeAttackKeys.onClientTick(mc);
        assertEquals(0,count(MeleeAction.RIGHT)); combat.setCoolDownTick(3); mouse(InputConstants.MOUSE_BUTTON_RIGHT,InputConstants.PRESS);
        combat.setCoolDownTick(0); MeleeAttackKeys.onClientTick(mc); MeleeAttackKeys.onClientTick(mc);
        assertEquals(1,count(MeleeAction.RIGHT));
    }
    @Test void rebindingOrUnbindingDiscardsQueuedClick(){
        combat.setCoolDownTick(2); mouse(InputConstants.MOUSE_BUTTON_RIGHT,InputConstants.PRESS);
        mc.options.keyUse.bind(InputConstants.Type.KEYBOARD.getOrCreate(66));
        combat.setCoolDownTick(0); MeleeAttackKeys.onClientTick(mc);
        assertEquals(0,count(MeleeAction.RIGHT));
        combat.setCoolDownTick(2); key(66,InputConstants.PRESS);
        mc.options.keyUse.unbound=true;
        combat.setCoolDownTick(0); MeleeAttackKeys.onClientTick(mc);
        assertEquals(0,count(MeleeAction.RIGHT));
    }
    @Test void bufferedClickIsCanceledOnSlotChangeOrPlayerReplacement(){
        combat.setCoolDownTick(2); mouse(InputConstants.MOUSE_BUTTON_RIGHT,InputConstants.PRESS); player.inventory.slot=1;
        combat.setCoolDownTick(0); MeleeAttackKeys.onClientTick(mc); assertEquals(0,count(MeleeAction.RIGHT));
        combat.setCoolDownTick(2); mouse(InputConstants.MOUSE_BUTTON_RIGHT,InputConstants.PRESS);
        var next=new LocalPlayer(); next.hand=new ItemStack(weapon,"first"); next.inventory.slot=1; mc.player=next;
        MeleeAttackKeys.onClientTick(mc); assertEquals(0,count(MeleeAction.RIGHT));
    }
    @Test void heldAttackRepeatsAtCooldownBoundaryAndMousePreReleaseStopsIt(){
        mouse(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.PRESS); assertEquals(1,count(MeleeAction.LEFT));
        combat.setCoolDownTick(0); MeleeAttackKeys.onClientTick(mc); assertEquals(2,count(MeleeAction.LEFT));
        releaseMouse(InputConstants.MOUSE_BUTTON_LEFT); combat.setCoolDownTick(0); MeleeAttackKeys.onClientTick(mc); assertEquals(2,count(MeleeAction.LEFT));
    }
    @Test void canceledMousePressWithOnlyPreDoesNotBeginHeldAttack(){
        MeleeAttackKeys.onMouseButtonPre(new InputEvent.MouseButton.Pre(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.PRESS));
        MeleeAttackKeys.onClientTick(mc); assertTrue(NetworkHandler.MESSAGES.isEmpty());
    }
    @Test void heldAttackDoesNotSurviveSlotChangeEvenWhenWeaponIdMatches(){
        mouse(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.PRESS); player.inventory.slot=1; player.hand=new ItemStack(weapon,"first");
        combat.setCoolDownTick(0); MeleeAttackKeys.onClientTick(mc); assertEquals(1,count(MeleeAction.LEFT));
    }
    @Test void keyRebindStopsAutoRepeatAndReleaseRemainsSafe(){
        key(65,InputConstants.PRESS); // not bound
        mc.options.keyAttack.bind(InputConstants.Type.KEYBOARD.getOrCreate(65)); key(65,InputConstants.PRESS);
        mc.options.keyAttack.bind(InputConstants.Type.KEYBOARD.getOrCreate(66));
        combat.setCoolDownTick(0); MeleeAttackKeys.onClientTick(mc); key(65,InputConstants.RELEASE);
        assertEquals(1,count(MeleeAction.LEFT));
    }
    @Test void leavingGameClearsBothHeldAndBufferedActions(){
        mouse(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.PRESS); combat.setCoolDownTick(2); mouse(InputConstants.MOUSE_BUTTON_RIGHT,InputConstants.PRESS);
        InputExtraCheck.active=false; MeleeAttackKeys.onClientTick(mc); InputExtraCheck.active=true;
        combat.setCoolDownTick(0); MeleeAttackKeys.onClientTick(mc);
        assertEquals(1,count(MeleeAction.LEFT)); assertEquals(0,count(MeleeAction.RIGHT));
    }
}
