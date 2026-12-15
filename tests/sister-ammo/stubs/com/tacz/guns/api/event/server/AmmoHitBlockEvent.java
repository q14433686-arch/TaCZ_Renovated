package com.tacz.guns.api.event.server;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
public record AmmoHitBlockEvent(Level level, BlockHitResult result, BlockState state, EntityKineticBullet ammo) {
    public Level getLevel() { return level; }
    public BlockHitResult getHitResult() { return result; }
    public BlockState getState() { return state; }
    public EntityKineticBullet getAmmo() { return ammo; }
}
