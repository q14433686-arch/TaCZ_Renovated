package cn.sh1rocu.tacz.compat.meshloader.model;

import com.tacz.guns.util.IlluminatedLights;

/** Both baked values and the captured policy matter when deciding whether a hand VBO can be reused. */
record PolyMeshLightKey(int environment, int illuminated, boolean realSky) {
    static PolyMeshLightKey fromQuantized(int light) {
        boolean realSky = IlluminatedLights.usesRealSky();
        return new PolyMeshLightKey(light, IlluminatedLights.resolve(light, realSky), realSky);
    }

    /** Light transitions retain the one-second throttle; effective policy changes never do. */
    boolean canReuseHand(PolyMeshLightKey previous, long elapsedMillis) {
        return previous != null && realSky == previous.realSky
                && (equals(previous) || (environment != previous.environment
                && elapsedMillis >= 0 && elapsedMillis < 1000));
    }
}
