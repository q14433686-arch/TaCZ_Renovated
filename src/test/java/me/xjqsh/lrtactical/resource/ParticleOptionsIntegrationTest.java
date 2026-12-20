package me.xjqsh.lrtactical.resource;

import com.google.gson.JsonParseException;
import io.netty.buffer.Unpooled;
import me.xjqsh.lrtactical.entity.GrenadeEntity;
import me.xjqsh.lrtactical.item.throwable.EntityData;
import me.xjqsh.lrtactical.item.throwable.area.EffectCloudThrowableData;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

/** Real Gson, particle registry, Netty and spawn methods; no running world or client is involved. */
@ExtendWith(EphemeralTestServerProvider.class)
class ParticleOptionsIntegrationTest {
    private static GrenadeEntity allocateWithoutWorld() throws ReflectiveOperationException {
        // writeSpawnData/readSpawnData only access the throwable's private fields. The
        // ephemeral server has no playable Level; follow the existing persistence test's
        // Unsafe allocation instead of pretending a client/server world was spawned.
        Class<?> unsafe = Class.forName("sun.misc.Unsafe");
        var field = unsafe.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return (GrenadeEntity) unsafe.getMethod("allocateInstance", Class.class).invoke(field.get(null), GrenadeEntity.class);
    }

    private static GrenadeEntity roundTrip(MinecraftServer server, ParticleOptions particle) throws Exception {
        var sender = allocateWithoutWorld();
        sender.setLife(47);
        sender.setThrowableGravity(0.125F);
        sender.setBounceFactor(0.625);
        sender.setShouldBounce(false);
        sender.setBrokeOnGround(true);
        sender.setTailParticle(particle);
        var received = allocateWithoutWorld();
        var wire = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
        try {
            sender.writeSpawnData(wire);
            wire.writeInt(0x12345678); // the decoder must stop exactly at the next field
            received.readSpawnData(wire);
            assertEquals(47, received.getLife());
            assertEquals(0.125F, received.getThrowableGravity());
            assertEquals(0.625, received.getBounceFactor());
            assertFalse(received.shouldBounce());
            assertTrue(received.isBrokeOnGround());
            assertEquals(0x12345678, wire.readInt());
            assertEquals(0, wire.readableBytes());
            return received;
        } finally {
            wire.release();
        }
    }

    @Test void nullableAndSimpleParticleSpawnFieldsRoundTrip(MinecraftServer server) throws Exception {
        assertNull(roundTrip(server, null).getTailParticle());
        assertSame(ParticleTypes.FLAME, roundTrip(server, ParticleTypes.FLAME).getTailParticle());
    }

    @Test void parameterizedParticleSpawnPreservesColorAndScale(MinecraftServer server) throws Exception {
        var particle = assertInstanceOf(DustParticleOptions.class,
                roundTrip(server, new DustParticleOptions(0xFF0000, 1.25F)).getTailParticle());
        assertEquals(1.25F, particle.getScale());
        assertEquals(1.0F, particle.getColor().x(), 0.0001F);
        assertEquals(0.0F, particle.getColor().y(), 0.0001F);
        assertEquals(0.0F, particle.getColor().z(), 0.0001F);
    }

    @Test void lrGsonParsesOptionalAndParameterizedParticles(MinecraftServer server) {
        assertNotNull(server.registryAccess());
        var gson = CommonAssetsManager.GSON;
        assertSame(ParticleTypes.SMOKE, gson.fromJson("{}", EntityData.class).getTailParticles());
        assertNull(gson.fromJson("{\"tail_particles\":null}", EntityData.class).getTailParticles());
        assertSame(ParticleTypes.FLAME,
                gson.fromJson("{\"tail_particles\":\"minecraft:flame\"}", EntityData.class).getTailParticles());
        var dust = assertInstanceOf(DustParticleOptions.class,
                gson.fromJson("{\"tail_particles\":\"minecraft:dust{color:16711680,scale:1.25f}\"}", EntityData.class)
                        .getTailParticles());
        assertEquals(1.25F, dust.getScale());
        assertEquals(1.0F, dust.getColor().x(), 0.0001F);
        assertNull(gson.fromJson("{\"particles\":null}", EffectCloudThrowableData.CloudData.class).getParticles());
        assertSame(ParticleTypes.FLAME, gson.fromJson("{\"particles\":\"minecraft:flame\"}",
                EffectCloudThrowableData.CloudData.class).getParticles());
        assertThrows(JsonParseException.class,
                () -> gson.fromJson("{\"tail_particles\":\"minecraft:no_such_particle\"}", EntityData.class));
        assertThrows(JsonParseException.class,
                () -> gson.fromJson("{\"tail_particles\":42}", EntityData.class));
    }
}
