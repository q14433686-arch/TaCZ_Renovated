package net.neoforged.neoforge.client.event;
public class InputEvent {
 public static class Key {private final int key,action; public Key(int k,int a){key=k;action=a;} public int getKey(){return key;} public int getAction(){return action;}}
 public static class MouseButton {
  protected final int button,action; MouseButton(int b,int a){button=b;action=a;}
  public int getButton(){return button;} public int getAction(){return action;}
  public static class Pre extends MouseButton {public Pre(int b,int a){super(b,a);}}
  public static class Post extends MouseButton {public Post(int b,int a){super(b,a);}}
 }
}
