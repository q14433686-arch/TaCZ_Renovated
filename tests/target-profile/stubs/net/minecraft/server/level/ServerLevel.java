package net.minecraft.server.level;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;

public class ServerLevel extends Level {
    private final MinecraftServer server = new MinecraftServer();
    public ServerLevel(boolean client) { super(client); }
    public MinecraftServer getServer() { return server; }

    public static final class MinecraftServer implements Executor {
        private final Services services = new Services();
        public Services services() { return services; }
        @Override public void execute(Runnable command) { command.run(); }
        public static final class Services {
            private final ProfileResolver profileResolver = new ProfileResolver();
            public ProfileResolver profileResolver() { return profileResolver; }
        }
        public static class ProfileResolver {
            public Optional<GameProfile> fetchByName(String name) { return Optional.empty(); }
            public Optional<GameProfile> fetchById(UUID id) { return Optional.empty(); }
        }
    }
}
