package net.minecraft.client;
import com.mojang.blaze3d.platform.InputConstants.Key;
public class KeyMapping {
 private Key key; public boolean down,unbound;
 public KeyMapping(Key key){this.key=key;}
 public Key getKey(){return key;} public void bind(Key value){key=value;}
 public boolean isUnbound(){return unbound;}
 public boolean isDown(){return down;}
 public boolean matches(Key other){return key.equals(other);}
}
