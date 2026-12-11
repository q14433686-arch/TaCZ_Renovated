package net.irisshaders.iris.api.v0;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.*;
/** Controllable reflection fixture; this is not the Iris release implementation. */
public final class IrisApi {
    public static final IrisApi INSTANCE = new IrisApi();
    public final Map<RenderPipeline, IrisProgram> assignments = new IdentityHashMap<>();
    public final Map<String, List<RenderPipeline>> attempts = new LinkedHashMap<>();
    public final Set<String> reject = new HashSet<>();
    public static IrisApi getInstance() { return INSTANCE; }
    public int getMinorApiRevision() { return 3; }
    public boolean isShaderPackInUse() { return true; }
    public boolean isRenderingShadowPass() { return false; }
    public void assignPipeline(RenderPipeline pipeline, IrisProgram program) {
        String location = String.valueOf(pipeline.getLocation());
        attempts.computeIfAbsent(location, ignored -> new ArrayList<>()).add(pipeline);
        if (reject.contains(location) || assignments.putIfAbsent(pipeline, program) != null) {
            throw new IllegalStateException("fixture rejected " + location);
        }
    }
}
