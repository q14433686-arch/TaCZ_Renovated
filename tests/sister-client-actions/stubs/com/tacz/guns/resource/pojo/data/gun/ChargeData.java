package com.tacz.guns.resource.pojo.data.gun;
public class ChargeData {
    public boolean isChargeDuringCooldown() { return true; }
    public ChargeType getChargeType() { return ChargeType.AUTO; }
    public float getIncreasePerTick() { return 0.2f; }
    public float getDecreasePerTick() { return 0.1f; }
    public float getDecreaseOnFire() { return 0.1f; }
    public float getMaxCharge() { return 1; }
    public float getFireThreshold() { return 0.6f; }
}
