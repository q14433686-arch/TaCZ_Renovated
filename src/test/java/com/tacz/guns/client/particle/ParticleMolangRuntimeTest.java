package com.tacz.guns.client.particle;

import com.tacz.guns.client.particle.bedrock.particle.runtime.ParticleMolangEnvironment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises generated constructors both on the ordinary classpath and under NeoForge. */
class ParticleMolangRuntimeTest {
    @Test
    void constantExpressionCanBeInstantiatedAndEvaluated() {
        var environment = new ParticleMolangEnvironment();
        var expression = environment.compile("12.5");
        assertEquals(12.5, expression.evaluate(environment.getContext()), 1e-6);
    }

    @Test
    void bundledSmokeRateCombinesDynamicVariablesAndRandom() {
        var environment = new ParticleMolangEnvironment();
        var expression = environment.compile("(v.smoke_count == 0 ? 15 : v.smoke_count) * math.random(0.25, 1)");
        environment.setVariable("smoke_count", 8);
        for (int i = 0; i < 20; i++) {
            double value = expression.evaluate(environment.getContext());
            assertTrue(value >= 2 && value <= 8, "smoke rate=" + value);
        }
    }
}
