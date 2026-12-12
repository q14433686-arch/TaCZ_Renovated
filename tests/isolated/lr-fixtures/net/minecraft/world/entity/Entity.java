package net.minecraft.world.entity; public class Entity {
 public float moveDist; public boolean grounded,crouching;
 public boolean onGround() { return grounded; } public boolean isCrouching() { return crouching; }
}
