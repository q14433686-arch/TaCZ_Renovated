package net.minecraft.client;
import net.minecraft.resources.Identifier;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
/** In-memory resources with optional blocking open; not a Minecraft resource manager. */
public final class Minecraft {
    private static final Minecraft INSTANCE = new Minecraft();
    public static Minecraft getInstance() { return INSTANCE; }
    public net.minecraft.client.player.LocalPlayer player;
    public final Gui gui = new Gui();
    public MouseHandler mouseHandler = new MouseHandler();
    public boolean active = true;
    public boolean isWindowActive() { return active; }
    public static final class Gui {
        public Object overlay, screen;
        public Object overlay() { return overlay; }
        public Object screen() { return screen; }
    }
    public static final class MouseHandler {
        public boolean grabbed = true;
        public boolean isMouseGrabbed() { return grabbed; }
    }
    public final Resources resources = new Resources();
    public Resources getResourceManager() { return resources; }
    private final Textures textures = new Textures();
    public Textures getTextureManager() { return textures; }

    /** Synthetic residency and upload checks; not Minecraft's texture manager or GPU. */
    public static final class Textures {
        public final List<Identifier> lookups = new ArrayList<>();
        public final Set<Identifier> resident = new HashSet<>();
        public boolean failNext, passOpen;
        public Object getTexture(Identifier id) {
            lookups.add(id);
            if (failNext) { failNext = false; throw new IllegalStateException("synthetic upload failure"); }
            if (passOpen && !resident.contains(id)) throw new IllegalStateException("synthetic upload inside a pass");
            resident.add(id);
            return id;
        }
        public void release(Identifier id) { resident.remove(id); }
        public void reset() { lookups.clear(); resident.clear(); failNext = false; passOpen = false; }
    }
    public static final class Resources {
        public final Map<Identifier, Resource> data = new ConcurrentHashMap<>();
        public Optional<Resource> getResource(Identifier id) { return Optional.ofNullable(data.get(id)); }
    }
    public static final class Resource {
        public final String key;
        public final AtomicInteger opens = new AtomicInteger();
        public CountDownLatch started, proceed;
        public Resource(String key) { this.key = key; }
        public InputStream open() throws IOException {
            opens.incrementAndGet();
            if (started != null) started.countDown();
            if (proceed != null) {
                try { if (!proceed.await(5, TimeUnit.SECONDS)) throw new IOException("fixture timeout"); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IOException(e); }
            }
            return new ByteArrayInputStream(key.getBytes(StandardCharsets.UTF_8));
        }
    }
}
