package com.tacz.guns.resource.index; import com.tacz.guns.resource.pojo.data.gun.*; import org.luaj.vm2.LuaTable;
public class CommonGunIndex { public GunData data=new GunData(); public LuaTable param=new LuaTable(),script; public boolean unloadAllowed=true;
 public GunData getGunData(){return data;} public BulletData getBulletData(){return new BulletData();} public LuaTable getScript(){return script;} public LuaTable getScriptParam(){return param;} public boolean canUnloadAmmo(){return unloadAllowed;} }
