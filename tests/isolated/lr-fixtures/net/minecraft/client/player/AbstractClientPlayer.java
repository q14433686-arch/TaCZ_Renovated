package net.minecraft.client.player;
import net.minecraft.world.entity.player.Player;
public class AbstractClientPlayer extends Player {
 public final ClientInput input=new ClientInput(); public final Avatar avatar=new Avatar();
 public Avatar avatarState() { return avatar; }
 public static class ClientInput { public Keys keyPresses=new Keys(false,false,false,false,false); }
 public record Keys(boolean forward,boolean backward,boolean left,boolean right,boolean jump) {}
 public static class Avatar { public float walk; public float getInterpolatedWalkDistance(float partial) { return walk; } }
}
