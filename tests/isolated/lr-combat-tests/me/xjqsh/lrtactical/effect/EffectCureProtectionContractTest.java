package me.xjqsh.lrtactical.effect;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import me.xjqsh.lrtactical.event.LrEffectCureEvents;
import me.xjqsh.lrtactical.init.ModEffects;
import me.xjqsh.lrtactical.mixin.common.ClearAllEffectsConsumeMixin;
import me.xjqsh.lrtactical.mixin.common.RemoveEffectsConsumeMixin;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import org.junit.jupiter.api.Test;
import java.lang.reflect.InvocationTargetException;
import static org.junit.jupiter.api.Assertions.*;

/** Production scopes, listeners and mixin handler methods; injection and event bus are fixtures. */
class EffectCureProtectionContractTest {
    private static boolean fire(LivingEntity entity,Holder<MobEffect> effect){
        var event=new MobEffectEvent.Remove(entity,effect); LrEffectCureEvents.onRemove(event); return !event.isCanceled();
    }
    private static boolean clear(LivingEntity entity,Operation<Boolean> operation) throws Exception {
        var method=ClearAllEffectsConsumeMixin.class.getDeclaredMethod("lrtactical$protectFlammable",LivingEntity.class,Operation.class);
        method.setAccessible(true); return (boolean)method.invoke(new ClearAllEffectsConsumeMixin(){},entity,operation);
    }
    private static boolean selective(LivingEntity entity,Holder<MobEffect> effect,Operation<Boolean> operation) throws Exception {
        var method=RemoveEffectsConsumeMixin.class.getDeclaredMethod("lrtactical$protectFlammable",LivingEntity.class,Holder.class,Operation.class);
        method.setAccessible(true); return (boolean)method.invoke(new RemoveEffectsConsumeMixin(){},entity,effect,operation);
    }
    @Test void clearAllProtectsOnlyFlammableAndOnlyForTheConsumingEntity() throws Exception {
        var user=new LivingEntity(); var other=new LivingEntity(); var normal=new Holder<>(new MobEffect());
        assertTrue(clear(user,args -> {
            assertFalse(fire(user,ModEffects.FLAMMABLE)); assertTrue(fire(user,normal));
            assertTrue(fire(other,ModEffects.FLAMMABLE)); return true;
        }));
        assertTrue(fire(user,ModEffects.FLAMMABLE)); // direct/command removal outside consume
    }
    @Test void selectiveCureKeepsFlammableButCanRemoveOtherEffects() throws Exception {
        var user=new LivingEntity(); var normal=new Holder<>(new MobEffect());
        Operation<Boolean> removal=args -> fire((LivingEntity)args[0],(Holder<MobEffect>)args[1]);
        assertFalse(selective(user,ModEffects.FLAMMABLE,removal)); assertTrue(selective(user,normal,removal));
        assertTrue(fire(user,ModEffects.FLAMMABLE));
    }
    @Test void nestedScopesRestoreTheOuterEntity() {
        var a=new LivingEntity(); var b=new LivingEntity();
        EffectCureProtection.duringConsume(a,()->{
            assertTrue(EffectCureProtection.isActive(a)); assertFalse(EffectCureProtection.isActive(b));
            EffectCureProtection.duringConsume(b,()->{assertTrue(EffectCureProtection.isActive(a));assertTrue(EffectCureProtection.isActive(b));return null;});
            assertTrue(EffectCureProtection.isActive(a)); assertFalse(EffectCureProtection.isActive(b)); return null;
        });
        assertFalse(EffectCureProtection.isActive(a)); assertFalse(EffectCureProtection.isActive(b));
    }
    @Test void exceptionNeverLeaksProtection() throws Exception {
        var user=new LivingEntity();
        assertThrows(InvocationTargetException.class,()->clear(user,args->{throw new IllegalStateException("test");}));
        assertFalse(EffectCureProtection.isActive(user)); assertTrue(fire(user,ModEffects.FLAMMABLE));
    }
    @Test void identityDoesNotConfuseEqualEntities(){
        class EqualEntity extends LivingEntity { @Override public boolean equals(Object other){return other instanceof EqualEntity;} @Override public int hashCode(){return 1;} }
        var first=new EqualEntity(); var replacement=new EqualEntity(); assertEquals(first,replacement);
        EffectCureProtection.duringConsume(first,()->{assertFalse(fire(first,ModEffects.FLAMMABLE));assertTrue(fire(replacement,ModEffects.FLAMMABLE));return null;});
    }
    @Test void nestedExceptionKeepsOuterScopeAndThenClearsIt(){
        var user=new LivingEntity();
        EffectCureProtection.duringConsume(user,()->{
            assertThrows(IllegalStateException.class,()->EffectCureProtection.duringConsume(user,()->{throw new IllegalStateException();}));
            assertTrue(EffectCureProtection.isActive(user)); return null;
        });
        assertFalse(EffectCureProtection.isActive(user));
    }
}
