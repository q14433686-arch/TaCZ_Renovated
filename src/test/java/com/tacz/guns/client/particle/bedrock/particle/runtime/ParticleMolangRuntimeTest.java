package com.tacz.guns.client.particle.bedrock.particle.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParticleMolangRuntimeTest {
    @Test
    void compilesAndEvaluatesAConstantExpression() {
        var environment = new ParticleMolangEnvironment();
        assertEquals(1.0, environment.eval("1"), 1.0e-9);
    }
}
