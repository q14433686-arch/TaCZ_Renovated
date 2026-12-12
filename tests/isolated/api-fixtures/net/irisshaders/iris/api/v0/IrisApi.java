package net.irisshaders.iris.api.v0;
/** Reflection fixture, not the Iris release API. */
public class IrisApi {
    public static final IrisApi INSTANCE = new IrisApi();
    public boolean shaderPack;
    public boolean failAssignment;
    public final java.util.Map<com.mojang.renderpearl.api.pipeline.RenderPipeline, IrisProgram> assignments = new java.util.IdentityHashMap<>();
    public static IrisApi getInstance() { return INSTANCE; }
    public boolean isShaderPackInUse() { return shaderPack; }
    public int getMinorApiRevision() { return 3; }
    public void assignPipeline(com.mojang.renderpearl.api.pipeline.RenderPipeline pipeline, IrisProgram program) {
        if (failAssignment || assignments.putIfAbsent(pipeline, program) != null) {
            throw new IllegalStateException("Shader already assigned");
        }
    }
}
