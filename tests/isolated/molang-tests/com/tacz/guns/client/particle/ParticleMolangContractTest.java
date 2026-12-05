package com.tacz.guns.client.particle;

import com.maydaymemory.mae.basic.IEvaluationContext;
import com.tacz.guns.client.particle.bedrock.particle.runtime.ParticleMolangEnvironment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Actual Molang/compiler and particle environment, with stub MC entities, not particle rendering. */
class ParticleMolangContractTest {
    @Test
    void contextImplementsTheUpstreamTimeInterface() {
        var env = new ParticleMolangEnvironment();
        IEvaluationContext context = env.getContext();
        context.prepareEvaluation(1.25f);
        assertEquals(1.25f, context.getTimeS(), 1e-6f);
    }

    @Test
    void emitterBindingUpdatesVariablesAndTime() {
        var env = new ParticleMolangEnvironment();
        env.bindEmitter(2, 8, .1f, .2f, .3f, .4f);
        assertEquals(2, env.getContext().getTimeS(), 1e-6);
        assertEquals(2, env.eval("variable.emitter_age"), 1e-6);
        assertEquals(8, env.eval("variable.emitter_lifetime"), 1e-6);
        assertEquals(.4, env.eval("variable.emitter_random_4"), 1e-6);
    }

    @Test
    void compiledParticleQueriesTrackNewBindings() {
        var env = new ParticleMolangEnvironment();
        var expression = env.compile("query.life_time + variable.particle_age");
        env.bindParticle(2, 5, 0, 0, 0, 0);
        assertEquals(4, expression.evaluate(env.getContext()), 1e-6);
        env.bindParticle(3, 5, 0, 0, 0, 0);
        assertEquals(6, expression.evaluate(env.getContext()), 1e-6);
    }

    @Test
    void queryDeltaTimeAndAnimationTimeUseContext() {
        var env = new ParticleMolangEnvironment();
        env.setDeltaTime(.025f);
        env.bindEmitter(1.5f, 10, 0, 0, 0, 0);
        assertEquals(.025, env.compile("query.delta_time").evaluate(env.getContext()), 1e-6);
        assertEquals(1.5, env.compile("query.anim_time").evaluate(env.getContext()), 1e-6);
    }

    @Test
    void variableAliasAndCustomInputsAreAvailable() {
        var env = new ParticleMolangEnvironment();
        env.setVariable("fixture", 7);
        assertEquals(7, env.eval("v.fixture"), 1e-6);
        assertEquals(8, env.compile("variable.fixture + 1").evaluate(env.getContext()), 1e-6);
    }

    @Test
    void separateEnvironmentsDoNotShareVariableStorage() {
        var a = new ParticleMolangEnvironment();
        var b = new ParticleMolangEnvironment();
        a.bindParticle(2, 4, 0, 0, 0, 0);
        b.bindParticle(7, 9, 0, 0, 0, 0);
        assertEquals(2, a.eval("variable.particle_age"), 1e-6);
        assertEquals(7, b.eval("variable.particle_age"), 1e-6);
    }

    @Test
    void entityQueriesReadTheBoundEntityFixture() {
        var env = new ParticleMolangEnvironment();
        var entity = new LivingEntity();
        entity.alive = true; entity.ground = true; entity.sprint = true; entity.sneak = false;
        entity.health = 12; entity.maxHealth = 20; entity.velocity = new Vec3(.3, .1, .4);
        env.bindEntity(entity);
        assertEquals(1, env.compile("query.is_alive").evaluate(env.getContext()), 1e-6);
        assertEquals(1, env.compile("query.is_on_ground").evaluate(env.getContext()), 1e-6);
        assertEquals(0, env.compile("query.is_sneaking").evaluate(env.getContext()), 1e-6);
        assertEquals(12, env.compile("query.health").evaluate(env.getContext()), 1e-6);
        assertEquals(20, env.compile("query.max_health").evaluate(env.getContext()), 1e-6);
        assertEquals(10, env.compile("query.ground_speed").evaluate(env.getContext()), 1e-6);
        assertEquals(2, env.compile("query.vertical_speed").evaluate(env.getContext()), 1e-6);
    }

    @Test
    void absentEntityQueriesAreNeutral() {
        var env = new ParticleMolangEnvironment();
        assertEquals(0, env.compile("query.is_alive").evaluate(env.getContext()), 1e-6);
        assertEquals(0, env.compile("query.health").evaluate(env.getContext()), 1e-6);
    }
}
