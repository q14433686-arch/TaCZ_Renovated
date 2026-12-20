package net.minecraft.world.item.component;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.Codec;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Minimal stub: this test does not exercise Minecraft's actual profile or skin APIs. */
public class ResolvableProfile {
    public static final Codec<ResolvableProfile> CODEC = new Codec<>();
    private final UUID id;
    private final String name;
    private final Map<String, Object> properties;

    protected ResolvableProfile(UUID id, String name, Map<String, Object> properties) {
        this.id = id;
        this.name = name;
        this.properties = properties;
    }

    public static ResolvableProfile createUnresolved(String name) {
        if (name.equals("throws")) {
            throw new IllegalArgumentException("test failure");
        }
        UUID id = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return new ResolvableProfile(id, name, Map.of());
    }

    public static ResolvableProfile createUnresolved(UUID id) {
        return new ResolvableProfile(id, "", Map.of());
    }

    public static ResolvableProfile createResolved(GameProfile profile) {
        return new ResolvableProfile(profile.id(), profile.name(), profile.properties());
    }

    public Optional<String> name() { return name.isEmpty() ? Optional.empty() : Optional.of(name); }

    public GameProfile partialProfile() {
        return new GameProfile(id, name, properties);
    }

    public String testName() {
        return name;
    }

    public static final class Dynamic extends ResolvableProfile {
        private final PlayerSkin.Patch patch;

        public Dynamic(UUID id, String name, PlayerSkin.Patch patch) {
            super(id, name, Map.of());
            this.patch = patch;
        }

        public PlayerSkin.Patch skinPatch() { return patch; }
    }
}
