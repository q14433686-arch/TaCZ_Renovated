package net.neoforged.neoforge.client.event;
import net.minecraft.client.multiplayer.ClientLevel; import net.minecraft.client.renderer.state.level.LevelRenderState;
public record ExtractLevelRenderStateEvent(ClientLevel level, LevelRenderState state) {
 public ClientLevel getLevel(){return level;} public LevelRenderState getRenderState(){return state;}
}
