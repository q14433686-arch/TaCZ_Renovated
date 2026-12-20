package net.minecraft.world.entity;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.phys.Vec3;

/** Position, facing and registry substitute; no real Minecraft registry is loaded. */
public class Entity {
    public Vec3 position = Vec3.ZERO, forward = new Vec3(0, 0, 1);
    public float height = 2;
    public boolean enchantmentAvailable = true;
    public Vec3 position() { return position; }
    public Vec3 getEyePosition() { return position.add(0, height / 2, 0); }
    public Vec3 getForward() { return forward; }
    public float getBbHeight() { return height; }
    public RegistryAccess registryAccess() { return new RegistryAccess(enchantmentAvailable); }
    public record RegistryAccess(boolean available) {
        public Registry lookupOrThrow(Object key) { return new Registry(available); }
    }
    public record Registry(boolean available) {
        public Optional<Holder<Enchantment>> get(ResourceKey<Enchantment> key) {
            return available ? Optional.of(new Holder<>(new Enchantment())) : Optional.empty();
        }
    }
}
