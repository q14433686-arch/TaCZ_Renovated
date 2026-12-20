package net.minecraft.client;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.input.KeyEvent; import net.minecraft.client.input.MouseButtonEvent;
public class KeyMapping {
 public Type type; public int code;
 public KeyMapping(String description, Type type, int code, Object category){this.type=type;this.code=code;}
 public void setBinding(Type type,int code){this.type=type;this.code=code;}
 public boolean isUnbound(){return code < 0;}
 public boolean matches(com.mojang.blaze3d.platform.InputConstants.Key key){return type==key.type() && code==key.value();}
 public boolean matches(KeyEvent key){return type==Type.KEYSYM && code==key.key();}
 public boolean matchesMouse(MouseButtonEvent key){return type==Type.MOUSE && code==key.info().button();}
}
