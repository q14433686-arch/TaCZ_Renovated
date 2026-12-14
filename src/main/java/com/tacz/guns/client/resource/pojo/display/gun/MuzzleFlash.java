package com.tacz.guns.client.resource.pojo.display.gun;

import com.google.gson.annotations.SerializedName;
import net.minecraft.resources.Identifier;

public class MuzzleFlash {
    @SerializedName("texture")
    protected Identifier texture = null;

    @SerializedName("scale")
    private float scale = 1;

    public Identifier getTexture() {
        return texture;
    }

    public float getScale() {
        return scale;
    }
    public boolean isRenew() {
        return getType() == Type.RENEW;
    }
    public boolean hasFlashLightLevel() { return flashLightLevel != null; }
    public int getFlashLightLevel() {
        return Math.max(0, Math.min(15, flashLightLevel == null ? 15 : flashLightLevel));
    }
    public Identifier getFirstPersonFlashId() {
        return firstPersonFlash;
    }
    public Identifier getThirdPersonFlashId() {
        return thirdPersonFlash;
    }
    public SmokeDirectionData.Config getSmokeDirectionConfig() {
        return SmokeDirectionData.parse(smokeDirections, smokeSpreadAngle, smokeDirection, smokeSpread);
    }
    public float getInitialSpeedScale() {
        return Float.isFinite(initialSpeedScale) ? initialSpeedScale : 1.0f;
    }
    public Identifier getFirstPersonSmokeId() {
        return firstPersonSmoke;
    }
    public Identifier getThirdPersonSmokeId() {
        return thirdPersonSmoke;
    }
    public float getSmokeScale() {
        return Float.isFinite(smokeScale) && smokeScale > 0f ? smokeScale : 0f;
    }
    public float getSmokeParticleCount() {
        return Float.isFinite(smokeParticleCount) ? smokeParticleCount : 0f;
    }
}
