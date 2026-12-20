package net.neoforged.neoforge.client.event;
public class InputEvent {
 public static class Key { private final int key, scan, modifiers, action;
  public Key(int key,int scan,int modifiers,int action){this.key=key;this.scan=scan;this.modifiers=modifiers;this.action=action;}
  public int getKey(){return key;} public int getScanCode(){return scan;} public int getModifiers(){return modifiers;} public int getAction(){return action;}}
 public static class MouseButton {
  public static class Post { private final int button,modifiers,action;
   public Post(int button,int modifiers,int action){this.button=button;this.modifiers=modifiers;this.action=action;}
   public int getButton(){return button;} public int getModifiers(){return modifiers;} public int getAction(){return action;} }
  public static class Pre { private final int button,modifiers,action; private boolean canceled;
   public Pre(int button,int modifiers,int action){this.button=button;this.modifiers=modifiers;this.action=action;}
   public int getButton(){return button;} public int getModifiers(){return modifiers;} public int getAction(){return action;}
   public boolean isCanceled(){return canceled;} public void setCanceled(boolean value){canceled=value;} }
 }
}
