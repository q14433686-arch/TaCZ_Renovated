package com.tacz.guns.client.particle.bedrock.particle.world;

import com.tacz.guns.client.particle.bedrock.particle.data.ParticleDescription;
import com.tacz.guns.client.render.scope.ScopeBodyRenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Maps Snowstorm materials onto the NeoForge 26.2 entity render types and this line's
 * existing scope-mask clones. Additive/emissive pipeline variants are intentionally not
 * registered here yet; the firing/submit integration must land with the target-specific
 * pipeline registration so it cannot silently borrow Fabric's render hooks.
 */
public final class SnowstormMaterials {
    private SnowstormMaterials() {
    }

    public static RenderType type(ParticleDescription description, boolean clipped, boolean hand) {
        Identifier texture = description.getTexture();
        return switch (description.getMaterial()) {
            case PARTICLES_OPAQUE -> clipped
                    ? ScopeBodyRenderTypes.clipped(texture)
                    : RenderTypes.entityCutout(texture);
            case PARTICLES_ALPHA, PARTICLES_BLEND -> clipped
                    ? ScopeBodyRenderTypes.flashTranslucent(texture)
                    : RenderTypes.entityTranslucent(texture);
            case ENERGY_SWIRL -> clipped
                    ? ScopeBodyRenderTypes.flashSwirlClipped(texture)
                    : RenderTypes.energySwirl(texture, 1, 1);
            case PARTICLES_ADD, PARTICLES_EMISSIVE -> clipped
                    ? ScopeBodyRenderTypes.flashSwirlClipped(texture)
                    : RenderTypes.entityTranslucent(texture);
        };
    }

    public static void clearTextures() {
    }
}
