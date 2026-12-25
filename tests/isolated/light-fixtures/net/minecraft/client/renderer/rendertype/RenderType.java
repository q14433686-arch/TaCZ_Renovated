package net.minecraft.client.renderer.rendertype;
public class RenderType {
    public final String name;
    public RenderType() { this(""); }
    public RenderType(String name) { this.name = name; }
    public static RenderType create(String name,RenderSetup setup){return new RenderType(name);}
}
