package net.irisshaders.iris.api.v0;
/** Reflection fixture, not the Iris release API. */
public class IrisApi {
    public static final IrisApi INSTANCE = new IrisApi();
    public boolean shaderPack;
    public static IrisApi getInstance() { return INSTANCE; }
    public boolean isShaderPackInUse() { return shaderPack; }
}
