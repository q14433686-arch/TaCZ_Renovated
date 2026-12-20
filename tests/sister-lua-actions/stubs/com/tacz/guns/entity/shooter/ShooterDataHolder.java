package com.tacz.guns.entity.shooter; import org.luaj.vm2.LuaValue; import com.tacz.guns.api.entity.ReloadState;
public class ShooterDataHolder { public net.minecraft.resources.Identifier currentGunId; public boolean gunScriptFailed; public long generation; public long drawGeneration(){return generation;} public long reloadTimestamp=-1,boltTimestamp=-1,shootTimestamp,heatTimestamp; public boolean isBolting; public float aimingProgress,chargeProgress;
 public ReloadState.StateType reloadStateType=ReloadState.StateType.NOT_RELOADING; public LuaValue scriptData=LuaValue.NIL;
 public boolean isDrawnGunItem(net.minecraft.world.item.ItemStack stack){return true;}
 public long getLastShootTimestampMillis(){return shootTimestamp;} }
