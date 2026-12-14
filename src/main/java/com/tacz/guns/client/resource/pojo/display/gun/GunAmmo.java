package com.tacz.guns.client.resource.pojo.display.gun;

import java.util.List;
import com.tacz.guns.client.resource.pojo.display.ammo.HitSurfaceParticle;

import com.google.gson.annotations.SerializedName;
import com.tacz.guns.client.resource.pojo.display.ammo.AmmoParticle;

import javax.annotation.Nullable;

public class GunAmmo {
    @Nullable
    @SerializedName("tracer_color")
    private String tracerColor = null;

    @Nullable
    @SerializedName("particle")
    private AmmoParticle particle = null;

    @Nullable
    @SerializedName("hit_surface_particles")
    private List<HitSurfaceParticle> hitSurfaceParticles = null;

    @Nullable
    public String getTracerColor() {
        return tracerColor;
    }

    @Nullable
    public AmmoParticle getParticle() {
        return particle;
    }
    @Nullable
    public List<HitSurfaceParticle> getHitSurfaceParticles() {
        return hitSurfaceParticles;
    }
}
