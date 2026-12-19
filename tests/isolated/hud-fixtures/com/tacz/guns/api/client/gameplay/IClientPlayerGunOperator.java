package com.tacz.guns.api.client.gameplay;
import com.tacz.guns.client.gameplay.ShotEnvelope;
public class IClientPlayerGunOperator {
    public static IClientPlayerGunOperator fromLocalPlayer(Object player) { return new IClientPlayerGunOperator(); }
    public Holder getDataHolder() { return new Holder(); }
    public static class Holder { public final ShotEnvelope hudShotEnvelope = new ShotEnvelope(); }
}
