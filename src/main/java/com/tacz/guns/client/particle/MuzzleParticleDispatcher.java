package com.tacz.guns.client.particle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.model.IFunctionalSubmitter;
import com.tacz.guns.client.particle.bedrock.particle.data.ParticleEffectDefinition;
import com.tacz.guns.client.particle.bedrock.particle.resource.ParticleDefinitionLoader;
import com.tacz.guns.client.particle.bedrock.particle.runtime.ParticleEmitterInstance;
import com.tacz.guns.client.particle.bedrock.particle.world.WorldEmitterManager;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.client.resource.pojo.display.gun.MuzzleFlash;
import com.tacz.guns.config.client.RenderConfig;
import com.tacz.guns.util.time.ClientGunTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/** Shot-to-Snowstorm bridge. Shot data is accepted only from client-side, non-cancelled fire events. */
public final class MuzzleParticleDispatcher {
    private static final long SHOT_WINDOW_MS = 250;
    private static final int MAX_SHOTS = 128;
    private static final Map<Integer, Shot> SHOTS = new HashMap<>();

    private static final class Shot {
        final long born = ClientGunTime.nowMillis();
        final Identifier gunId;
        final Identifier displayId;
        final MuzzleEffectParameters parameters;
        ParticleEmitterInstance handFlash;
        ParticleEmitterInstance worldFlash;
        ParticleEmitterInstance smoke;
        boolean emittedFlash;
        boolean emittedSmoke;

        Shot(Identifier gunId, Identifier displayId, MuzzleEffectParameters parameters) {
            this.gunId = gunId;
            this.displayId = displayId;
            this.parameters = parameters;
        }
    }

    private MuzzleParticleDispatcher() {
    }

    public static void onShot(GunFireEvent event) {
        prune(ClientGunTime.nowMillis());
        if (!event.getLogicalSide().isClient()) return;
        var minecraft = Minecraft.getInstance();
        if (minecraft.level == null || event.getShooter().level() != minecraft.level) return;
        ItemStack stack = event.getGunItemStack();
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null) return;
        GunDisplayInstance display = com.tacz.guns.api.TimelessAPI.getGunDisplay(stack).orElse(null);
        MuzzleFlash muzzleFlash = display == null ? null : display.getMuzzleFlash();
        if (muzzleFlash == null || !muzzleFlash.isRenew()) return;
        var attachment = MuzzleAttachment.of(stack);
        var parameters = MuzzleEffectParameters.resolve(muzzleFlash, attachment.data(), attachment.silenced());
        if (parameters == null) return;
        if (SHOTS.size() >= MAX_SHOTS && !SHOTS.containsKey(event.getShooter().getId())) {
            SHOTS.remove(SHOTS.keySet().iterator().next());
        }
        SHOTS.put(event.getShooter().getId(), new Shot(gun.getGunId(stack), gun.getGunDisplayId(stack), parameters));
    }

    /** Keep the first-person gun/model bright for the short authored flash interval. */
    public static int firstPersonPackedLight(ItemStack stack, int packedLight, int owner) {
        prune(ClientGunTime.nowMillis());
        Shot shot = SHOTS.get(owner);
        if (shot == null) return packedLight;
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null) return packedLight;
        long now = ClientGunTime.nowMillis();
        if (!shouldLightFirstPerson(shot.born, now, shot.parameters,
                shot.gunId.equals(gun.getGunId(stack)), shot.displayId.equals(gun.getGunDisplayId(stack)))) return packedLight;
        return MuzzleEffectParameters.raisePackedBlockLight(packedLight, shot.parameters.flashLight());
    }

    static boolean shouldLightFirstPerson(long born, long now, MuzzleEffectParameters parameters,
                                          boolean matchingGun, boolean matchingDisplay) {
        return now >= born && now - born <= 50 && parameters.hasFlash() && parameters.firstFlash() != null
                && matchingGun && matchingDisplay;
    }

    /** Called from the model's muzzle-locator extraction. Returns true when renew owns the locator. */
    public static boolean extract(ItemStack stack, IFunctionalSubmitter.ExtractionContext context, int owner) {
        prune(ClientGunTime.nowMillis());
        GunDisplayInstance display = com.tacz.guns.api.TimelessAPI.getGunDisplay(stack).orElse(null);
        MuzzleFlash muzzleFlash = display == null ? null : display.getMuzzleFlash();
        if (muzzleFlash == null || !muzzleFlash.isRenew()) return false;
        if (com.tacz.guns.compat.iris.IrisCompat.isRenderShadow()) return true;
        var gun = IGun.getIGunOrNull(stack);
        if (gun == null || owner < 0) return true;
        Shot shot = SHOTS.get(owner);
        long now = ClientGunTime.nowMillis();
        if (shot == null || now < shot.born || now - shot.born > SHOT_WINDOW_MS
                || !shot.gunId.equals(gun.getGunId(stack)) || !shot.displayId.equals(gun.getGunDisplayId(stack))) {
            return true;
        }

        boolean first = context.displayContext() != null && context.displayContext().firstPerson();
        if (!first && !com.tacz.guns.client.renderer.item.GunItemRendererWrapper.IS_MAIN_HAND_SUBMIT) return true;
        PoseStack muzzlePose = copy(context.poseStack());
        float offset = MuzzleAttachment.of(stack).offsetBb();
        if (offset != 0) muzzlePose.translate(0, 0, -offset / 16f);
        Matrix4f locator = new Matrix4f(muzzlePose.last().pose());
        Matrix4f world = worldPose(locator, first);
        var runtime = WorldEmitterManager.getInstance();
        var loader = ParticleDefinitionLoader.getInstance();
        MuzzleEffectParameters parameters = shot.parameters;

        if (!shot.emittedSmoke) {
            shot.emittedSmoke = true;
            Identifier smokeId = first ? parameters.firstSmoke() : parameters.thirdSmoke();
            if (parameters.smokeEnabled() && RenderConfig.RENDER_MUZZLE_SMOKE.get() && smokeId != null) {
                ParticleEffectDefinition definition = loader.getDefinition(smokeId);
                if (definition != null) {
                    shot.smoke = runtime.addEmitter(Minecraft.getInstance().level, world, Vec3.ZERO,
                            definition, "", Minecraft.getInstance().level.getEntity(owner), parameters::bindSmoke);
                    if (shot.smoke != null) {
                        runtime.bindAnimated(shot.smoke, owner, shot.gunId, null, false, locator, world, -offset / 16f);
                    }
                }
            }
        }

        Identifier flashId = first ? parameters.firstFlash() : parameters.thirdFlash();
        if (!shot.emittedFlash && parameters.hasFlash() && flashId != null) {
            shot.emittedFlash = true;
            ParticleEffectDefinition definition = loader.getDefinition(flashId);
            if (definition != null) {
                var emitter = runtime.addEmitter(Minecraft.getInstance().level, world, Vec3.ZERO,
                        definition, "", Minecraft.getInstance().level.getEntity(owner), parameters::bindFlash);
                if (emitter != null) {
                    runtime.bindAnimated(emitter, owner, shot.gunId,
                            first ? com.tacz.guns.client.model.GunModelConstant.MUZZLE_FLASH_ORIGIN_NODE : null,
                            first, locator, world, -offset / 16f);
                    if (first) shot.handFlash = emitter;
                    else shot.worldFlash = emitter;
                }
            }
        }

        // The hand path has no level-owned collector callback. Queue frozen callbacks that
        // submit the emitter only while this muzzle locator is part of the current extraction.
        if (first) {
            if (shot.handFlash != null) {
                var emitter = shot.handFlash;
                int light = context.light();
                context.add(collector -> runtime.submitBoundEmitter(emitter, collector, true, light));
            }
        }
        return true;
    }

    private static Matrix4f worldPose(Matrix4f locator, boolean first) {
        if (first) return com.tacz.guns.client.renderer.item.GunItemRendererWrapper.muzzleWorldPose(locator);
        var camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
        return new Matrix4f().translation((float) camera.x, (float) camera.y, (float) camera.z).mul(locator);
    }

    private static PoseStack copy(PoseStack source) {
        PoseStack copy = new PoseStack();
        copy.last().pose().set(source.last().pose());
        copy.last().normal().set(source.last().normal());
        return copy;
    }

    private static void prune(long now) {
        SHOTS.values().removeIf(shot -> now < shot.born || now - shot.born > SHOT_WINDOW_MS);
    }

    public static void clear() {
        SHOTS.clear();
    }
}
