package me.xjqsh.lrtactical.capability;

import com.tacz.guns.network.NetworkHandler;
import me.xjqsh.lrtactical.api.item.IMeleeWeapon;
import me.xjqsh.lrtactical.api.melee.MeleeAction;
import me.xjqsh.lrtactical.item.melee.CombatData;
import me.xjqsh.lrtactical.network.LrClientBridge;
import me.xjqsh.lrtactical.network.ServerMessageMeleeAnimation;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/** Real CombatProperties with synthetic player, inventory, weapon and network dependencies. */
class CombatPropertiesContractTest {
    private static final Vec3 CLIENT_POSITION = new Vec3(9999, 9999, 9999);
    private static final Vec3 CLIENT_DIRECTION = new Vec3(-1, 0, 0);
    private static final class Weapon implements IMeleeWeapon {
        int cooldown=4, delay=2, draw=0, putAway=0;
        boolean allowed=true, sprinting=true;
        CombatData.MeleeMovement movement;
        Consumer<Attack> onAttack = unused -> {};
        final List<Attack> attacks = new ArrayList<>();
        final List<Integer> cooldownCombos = new ArrayList<>();
        final List<Integer> delayCombos = new ArrayList<>();
        public Identifier getId(ItemStack stack){return new Identifier(stack.id);}
        public void setId(ItemStack stack,Identifier id){}
        public boolean isSame(ItemStack a,ItemStack b){return a.getItem()==b.getItem() && Objects.equals(a.id,b.id);}
        public int getDrawTime(ItemStack stack){return draw;}
        public int getPutAwayTime(ItemStack stack){return putAway;}
        public boolean canAttack(Player player,ItemStack stack,MeleeAction action){return allowed;}
        public int getAttackCoolDown(ItemStack stack,MeleeAction action,int combo){cooldownCombos.add(combo);return cooldown;}
        public int getAttackDelay(ItemStack stack,MeleeAction action,int combo){delayCombos.add(combo);return delay;}
        public CombatData.MeleeMovement getAttackMovement(ItemStack stack,MeleeAction action,int combo){return movement;}
        public boolean canSprintingAttack(){return sprinting;}
        public int performAttack(ServerPlayer player,ItemStack stack,MeleeAction action,Vec3 origin,Vec3 direction,int combo){
            var attack=new Attack(action,origin,direction,combo); attacks.add(attack); onAttack.accept(attack); return 1;
        }
    }
    private record Attack(MeleeAction action,Vec3 origin,Vec3 direction,int combo) {}
    private static CombatProperties held(Player player,Weapon weapon){
        player.hand=new ItemStack(weapon,"first"); return new CombatProperties(player);
    }
    private static boolean attack(CombatProperties state,MeleeAction action){return state.preAttack(action,CLIENT_POSITION,CLIENT_DIRECTION);}
    private static void ticks(CombatProperties state,int count){for(int i=0;i<count;i++) state.tick();}
    @BeforeEach void reset(){NetworkHandler.MESSAGES.clear();LrClientBridge.invocations=0;}

    @Test void delayedServerHitUsesCurrentAuthoritativeAimNotClientVectors(){
        var player=new ServerPlayer(); var weapon=new Weapon(); var state=held(player,weapon);
        assertTrue(attack(state,MeleeAction.LEFT)); assertEquals(1,state.getActionCount(MeleeAction.LEFT));
        assertEquals(List.of(0),weapon.cooldownCombos); assertEquals(List.of(0),weapon.delayCombos);
        player.eyes=new Vec3(5,6,7); player.look=new Vec3(0,0,10);
        state.tick(); assertTrue(weapon.attacks.isEmpty()); state.tick();
        assertEquals(List.of(new Attack(MeleeAction.LEFT,player.eyes,new Vec3(0,0,1),0)),weapon.attacks);
        assertEquals(List.of(new ServerMessageMeleeAnimation(19,MeleeAction.LEFT,0)),NetworkHandler.MESSAGES);
    }

    @Test void subsequentAttacksUseMatchingComboForCooldownDelayAndSettlement(){
        var player=new ServerPlayer(); var weapon=new Weapon(); weapon.delay=1; var state=held(player,weapon);
        assertTrue(attack(state,MeleeAction.LEFT)); ticks(state,3);
        assertTrue(attack(state,MeleeAction.LEFT)); state.tick();
        assertEquals(List.of(0,1),weapon.cooldownCombos); assertEquals(List.of(0,1),weapon.delayCombos);
        assertEquals(List.of(0,1),weapon.attacks.stream().map(Attack::combo).toList());
    }

    @Test void bufferOnlyAcceptsNearReadyAndKeepsLatestAction(){
        var player=new ServerPlayer(); var weapon=new Weapon(); weapon.cooldown=12; weapon.delay=1; var state=held(player,weapon);
        assertTrue(attack(state,MeleeAction.LEFT));
        assertFalse(attack(state,MeleeAction.LEFT)); assertFalse(state.hasPendingAttack());
        ticks(state,6); assertEquals(5,state.getCoolDownTick());
        assertFalse(attack(state,MeleeAction.LEFT)); assertTrue(state.hasPendingAttack());
        assertFalse(attack(state,MeleeAction.RIGHT)); ticks(state,5);
        assertFalse(state.hasPendingAttack()); assertEquals(1,state.getActionCount(MeleeAction.RIGHT));
        state.tick(); assertEquals(List.of(MeleeAction.LEFT,MeleeAction.RIGHT),weapon.attacks.stream().map(Attack::action).toList());
    }

    @Test void switchingSlotCancelsDelayedHitEvenForSameCustomIdentity(){
        var player=new ServerPlayer(); var weapon=new Weapon(); var state=held(player,weapon);
        assertTrue(attack(state,MeleeAction.LEFT));
        player.inventory.slot=1; player.hand=new ItemStack(weapon,"first"); ticks(state,4);
        assertTrue(weapon.attacks.isEmpty()); assertEquals(0,state.getActionCount(MeleeAction.LEFT));
    }

    @Test void switchingSlotBeforePacketResetsDrawAndInvalidatesOldPending(){
        var player=new ServerPlayer(); var weapon=new Weapon(); var state=held(player,weapon);
        assertTrue(attack(state,MeleeAction.LEFT)); assertFalse(attack(state,MeleeAction.RIGHT));
        assertTrue(state.hasPendingAttack()); weapon.draw=10; player.inventory.slot=2;
        assertFalse(attack(state,MeleeAction.LEFT)); assertFalse(state.hasPendingAttack());
        assertTrue(state.isDrawing()); ticks(state,10); assertTrue(weapon.attacks.isEmpty());
        assertTrue(attack(state,MeleeAction.LEFT)); ticks(state,2);
        assertEquals(0,weapon.attacks.getFirst().combo());
    }

    @Test void changingCustomIdInSameSlotCancelsDelayedAndCombo(){
        var player=new ServerPlayer(); var weapon=new Weapon(); var state=held(player,weapon);
        assertTrue(attack(state,MeleeAction.LEFT)); player.hand=new ItemStack(weapon,"second");
        state.tick(); assertTrue(weapon.attacks.isEmpty()); assertEquals(0,state.getActionCount(MeleeAction.LEFT));
    }

    @Test void deathOrSpectatorDuringWindupCancelsDamage(){
        var player=new ServerPlayer(); var weapon=new Weapon(); var state=held(player,weapon);
        assertTrue(attack(state,MeleeAction.LEFT)); player.alive=false; ticks(state,2); assertTrue(weapon.attacks.isEmpty());
        player.alive=true; state.setCoolDownTick(0); assertTrue(attack(state,MeleeAction.LEFT));
        player.spectator=true; ticks(state,2); assertTrue(weapon.attacks.isEmpty());
    }

    @Test void rejectsDeadSpectatorsDisabledActionAndMissingWeapon(){
        var player=new ServerPlayer(); var weapon=new Weapon(); var state=held(player,weapon);
        player.alive=false; assertFalse(attack(state,MeleeAction.LEFT)); player.alive=true;
        player.spectator=true; assertFalse(attack(state,MeleeAction.LEFT)); player.spectator=false;
        weapon.allowed=false; assertFalse(attack(state,MeleeAction.LEFT)); weapon.allowed=true;
        assertFalse(attack(state,null)); player.hand=ItemStack.EMPTY; assertFalse(attack(state,MeleeAction.LEFT));
        assertEquals(0,state.getActionCount(MeleeAction.LEFT)); assertTrue(NetworkHandler.MESSAGES.isEmpty());
    }

    @Test void zeroOrNegativeConfiguredCooldownCannotFloodSameServerTick(){
        var player=new ServerPlayer(); var weapon=new Weapon(); weapon.cooldown=-10; weapon.delay=0; var state=held(player,weapon);
        assertTrue(attack(state,MeleeAction.LEFT)); assertFalse(attack(state,MeleeAction.LEFT));
        assertEquals(1,weapon.attacks.size()); assertTrue(state.hasPendingAttack());
        state.tick(); assertEquals(2,weapon.attacks.size());
        assertFalse(state.hasPendingAttack()); state.tick(); assertEquals(2,weapon.attacks.size());
    }

    @Test void immediateDelayedAttackStillUsesServerPosition(){
        var player=new ServerPlayer(); var weapon=new Weapon(); weapon.delay=0; var state=held(player,weapon);
        assertTrue(attack(state,MeleeAction.RIGHT)); assertEquals(1,weapon.attacks.size());
        assertEquals(player.eyes,weapon.attacks.getFirst().origin());
        assertEquals(player.look,weapon.attacks.getFirst().direction());
    }

    @Test void reentrantAttackCanScheduleAnotherDelayedActionWithoutConcurrentModification(){
        var player=new ServerPlayer(); var weapon=new Weapon(); weapon.delay=1; var state=held(player,weapon);
        weapon.onAttack=hit -> { if(hit.combo()==0){state.setCoolDownTick(0);assertTrue(attack(state,MeleeAction.LEFT));} };
        assertTrue(attack(state,MeleeAction.LEFT)); assertDoesNotThrow(state::tick);
        assertEquals(1,weapon.attacks.size()); assertDoesNotThrow(state::tick);
        assertEquals(List.of(0,1),weapon.attacks.stream().map(Attack::combo).toList());
    }

    @Test void reentrantSlotChangeCancelsOtherAttacksAlreadyDueInTheSameTick(){
        var player=new ServerPlayer(); var weapon=new Weapon(); weapon.cooldown=1; weapon.delay=2;
        var state=held(player,weapon);
        weapon.onAttack=hit -> { if(hit.combo()==0){
            player.inventory.slot=1;
            player.hand=new ItemStack(weapon,"first"); // same custom identity, different slot
        }};
        assertTrue(attack(state,MeleeAction.LEFT)); state.tick();
        weapon.delay=1; assertTrue(attack(state,MeleeAction.LEFT));
        state.tick();
        assertEquals(List.of(0),weapon.attacks.stream().map(Attack::combo).toList());
        assertEquals(0,state.getActionCount(MeleeAction.LEFT));
    }

    @Test void clientSchedulesMovementOnlyAndSuppressesSprintOnCooldown(){
        var player=new Player(true); var weapon=new Weapon(); weapon.movement=new CombatData.MeleeMovement(1,2);
        weapon.sprinting=false; player.grounded=false; player.sprinting=true; var state=held(player,weapon);
        assertTrue(attack(state,MeleeAction.LEFT)); assertEquals(1,LrClientBridge.invocations);
        state.tick(); assertFalse(player.sprinting); assertEquals(new Vec3(0,0,1),player.movement);
        assertTrue(weapon.attacks.isEmpty()); assertTrue(NetworkHandler.MESSAGES.isEmpty());
    }

    @Test void clientNeverExecutesEarlyInputAsServerPending(){
        var player=new Player(true); var weapon=new Weapon(); var state=held(player,weapon);
        assertTrue(attack(state,MeleeAction.LEFT)); assertFalse(attack(state,MeleeAction.RIGHT));
        assertFalse(state.hasPendingAttack()); ticks(state,5); assertEquals(0,state.getActionCount(MeleeAction.RIGHT));
    }

    @Test void differentActionsHaveIndependentComboSequences(){
        var player=new ServerPlayer(); var weapon=new Weapon(); weapon.cooldown=1; weapon.delay=0; var state=held(player,weapon);
        assertTrue(attack(state,MeleeAction.LEFT)); state.tick(); assertTrue(attack(state,MeleeAction.RIGHT));
        state.tick(); assertTrue(attack(state,MeleeAction.LEFT));
        assertEquals(List.of(0,0,1),weapon.attacks.stream().map(Attack::combo).toList());
    }
}
