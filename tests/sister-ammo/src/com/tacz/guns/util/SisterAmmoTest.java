package com.tacz.guns.util;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.config.common.AmmoConfig;
import com.tacz.guns.config.util.AmmoBlockConfigRead;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.event.ammo.DestroyGlassBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Team;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Production config/ray-target/block-hit logic against controlled game API stubs. */
public final class SisterAmmoTest {
    public static void main(String[] args) throws Exception {
        AmmoConfig.init(new ModConfigSpec.Builder());
        blocks();
        targets();
        integrationWiring();
        System.out.println("Sister ammo block and entity regression tests passed");
    }

    private static void blocks() {
        yes(AmmoConfig.DEFAULT_DESTROY_BLOCKS.equals(AmmoConfig.DESTROY_BLOCKS.get()), "default c: glass tags");
        try {
            @SuppressWarnings({"unchecked", "rawtypes"}) List<String> invalid = (List) List.of(123);
            AmmoConfig.PASS_THROUGH_BLOCKS.set(invalid);
            throw new AssertionError("non-string block list accepted");
        } catch (IllegalArgumentException expected) { }
        try {
            AmmoConfig.BULLET_DAMAGE_IGNORE_LIST.set(List.of("bad id"));
            throw new AssertionError("invalid entity ID accepted");
        } catch (IllegalArgumentException expected) { }
        AmmoConfig.PASS_THROUGH_BLOCKS.set(List.of("fixture:late_block", " #fixture:thin ", "bad id", "#"));
        AmmoConfig.DESTROY_BLOCKS.set(List.of("#fixture:glass"));
        AmmoBlockConfigRead.init();
        yes(GunMod.LOGGER.warnings == 2, "bad identifiers logged and skipped");
        Block late = new Block();
        var lateState = new BlockState(late, 0.3f);
        yes(!AmmoBlockConfigRead.canPassThrough(lateState), "unregistered block does not default to air");
        BuiltInRegistries.BLOCK.register(late, "fixture:late_block");
        yes(AmmoBlockConfigRead.canPassThrough(lateState), "ID resolves after late registry setup");
        var thin = new BlockState(new Block(), 0.3f);
        thin.tags.add(tag("fixture:thin"));
        yes(AmmoBlockConfigRead.canPassThrough(thin), "tag matches");
        thin.tags.clear();
        yes(!AmmoBlockConfigRead.canPassThrough(thin), "tag updates are live");

        AmmoConfig.DESTROY_BLOCKS.set(List.of("#forge:glass", "#forge:glass_panes"));
        AmmoBlockConfigRead.init();
        yes(AmmoConfig.DESTROY_BLOCKS.get().equals(AmmoConfig.DEFAULT_DESTROY_BLOCKS)
                && AmmoConfig.DESTROY_BLOCKS.saves == 1, "migrate only exact obsolete default");
        AmmoConfig.DESTROY_BLOCKS.set(List.of("#fixture:glass"));
        AmmoBlockConfigRead.init();
        yes(AmmoConfig.DESTROY_BLOCKS.saves == 1, "custom list not rewritten");

        var level = new Level();
        var owner = new Entity(new EntityType(), 0);
        var bullet = new EntityKineticBullet(level, owner);
        var glass = new BlockState(new Block(), 0.3f);
        glass.tags.add(tag("fixture:glass"));
        var event = new AmmoHitBlockEvent(level, new BlockHitResult(new BlockPos(0,0,0)), glass, bullet);
        DestroyGlassBlock.onAmmoHitBlock(event);
        yes(level.destroyed == 1 && !level.drops && level.destroyOwner == owner, "matching glass breaks without drops");
        glass.hardness = 2;
        DestroyGlassBlock.onAmmoHitBlock(event);
        glass.hardness = -1;
        DestroyGlassBlock.onAmmoHitBlock(event);
        glass.hardness = Float.NaN;
        DestroyGlassBlock.onAmmoHitBlock(event);
        yes(level.destroyed == 1, "hard, unbreakable and invalid hardness are protected");
        glass.hardness = 0.3f;
        AmmoConfig.DESTROY_GLASS.set(false);
        DestroyGlassBlock.onAmmoHitBlock(event);
        yes(level.destroyed == 1, "destruction switch");
    }

    private static void targets() {
        var pigType = new EntityType();
        var enemyType = new EntityType();
        var dragonType = new EntityType();
        BuiltInRegistries.ENTITY_TYPE.register(pigType, "minecraft:pig");
        BuiltInRegistries.ENTITY_TYPE.register(enemyType, "fixture:enemy");
        BuiltInRegistries.ENTITY_TYPE.register(dragonType, "minecraft:ender_dragon");
        var owner = new Entity(enemyType, 0);
        var team = new Team(false);
        owner.team = team;
        var ally = new Entity(pigType, 2);
        ally.team = team;
        var enemy = new Entity(enemyType, 4);
        var level = new Level();
        level.entities.add(ally);
        level.entities.add(enemy);
        var bullet = new EntityKineticBullet(level, owner);
        var start = new Vec3(0,0,0);
        var end = new Vec3(10,0,0);
        yes(EntityUtil.findEntityOnPath(bullet, start, end).getEntity() == ally, "team filtering defaults off");
        AmmoConfig.IGNORE_TEAM_FRIENDLY_FIRE.set(true);
        yes(EntityUtil.findEntityOnPath(bullet, start, end).getEntity() == enemy, "ally filtered before nearest selection");
        yes(EntityUtil.findEntitiesOnPath(bullet, start, end).size() == 1, "ally not counted by multi-hit selection");
        team.friendlyFire = true;
        yes(EntityUtil.findEntityOnPath(bullet, start, end).getEntity() == ally, "friendly-fire teams remain hittable");
        AmmoConfig.ENABLE_BULLET_DAMAGE_IGNORE_LIST.set(true);
        AmmoConfig.BULLET_DAMAGE_IGNORE_LIST.set(List.of("minecraft:pig", "minecraft:ender_dragon"));
        yes(EntityUtil.isBulletDamageIgnored(ally), "actual default registry entity remains selectable");
        yes(!EntityUtil.isBulletDamageIgnored(new Entity(new EntityType(), 1)), "unregistered type is not defaulted to pig");
        var dragon = new Entity(dragonType, 5);
        yes(EntityUtil.isBulletDamageIgnored(new EnderDragonPart(dragon, 5)), "dragon part uses parent type");
        yes(EntityUtil.findEntityOnPath(bullet, start, end).getEntity() == enemy, "ignored pig does not hide enemy");
        AmmoConfig.ENABLE_BULLET_DAMAGE_IGNORE_LIST.set(false);
        yes(!EntityUtil.isBulletDamageIgnored(ally), "ignore list switch");
    }

    private static void integrationWiring() throws Exception {
        Path root = Path.of("src/main/java/com/tacz/guns");
        String reload = Files.readString(root.resolve("event/LoadingConfigEvent.java"));
        String rays = Files.readString(root.resolve("util/block/BlockRayTrace.java"));
        String bullet = Files.readString(root.resolve("entity/EntityKineticBullet.java"));
        String explosion = Files.readString(root.resolve("util/block/ProjectileExplosion.java"));
        yes(reload.contains("AmmoBlockConfigRead.init()") && reload.contains("tacz-common.toml"), "common config reload wired");
        yes(rays.contains("AmmoBlockConfigRead.canPassThrough(blockState)"), "pass-through used by block ray");
        yes(bullet.contains("if (EntityUtil.isBulletDamageIgnored(result.getEntity())) return;"), "direct target protection");
        yes(bullet.contains("entity == null || EntityUtil.isBulletDamageIgnored(entity)"), "event-retarget protection");
        int ignore = explosion.indexOf("EntityUtil.isBulletDamageIgnored(entity)");
        int damage = explosion.indexOf("entity.hurt(");
        yes(ignore >= 0 && damage > ignore, "explosion exclusion precedes damage and knockback");
    }

    private static TagKey<Block> tag(String id) { return TagKey.create(Registries.BLOCK, Identifier.parse(id)); }
    private static void yes(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
