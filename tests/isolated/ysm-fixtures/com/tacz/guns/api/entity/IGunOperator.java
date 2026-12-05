package com.tacz.guns.api.entity;
public interface IGunOperator {
 long getSynShootCoolDown(); float getSynAimingProgress(); ReloadState getSynReloadState();
 long getSynMeleeCoolDown(); long getSynDrawCoolDown();
}
