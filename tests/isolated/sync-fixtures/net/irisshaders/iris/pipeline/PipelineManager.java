package net.irisshaders.iris.pipeline;

import com.tacz.guns.compat.iris.IrisScopePipelineCompat;
import net.irisshaders.iris.shaderpack.materialmap.NamespacedId;
import java.util.*;

/** Synthetic Iris shape. A scope prepare can fail after switching current, as the real manager can. */
public final class PipelineManager {
    private final Map<NamespacedId, Object> pipelinesPerDimension = new HashMap<>();
    public final List<NamespacedId> calls = new ArrayList<>();
    public final List<Boolean> buildingWindowAtCall = new ArrayList<>();
    public Object pipeline;
    public int scopeBuilds;
    public boolean interceptScope, failAfterScopeSwitch, failBeforeRestore;
    public void register(NamespacedId id, Object value) { pipelinesPerDimension.put(id, value); }
    public Object getPipelineNullable() { return pipeline; }
    public Object preparePipeline(NamespacedId id) {
        calls.add(id);
        buildingWindowAtCall.add(IrisScopePipelineCompat.isBuildingScopePipeline());
        boolean scope = "scope_pip".equals(id.path());
        if (!scope && failBeforeRestore) throw new IllegalStateException("fixture restore failed before switching");
        boolean absent = !pipelinesPerDimension.containsKey(id);
        if (absent && scope) scopeBuilds++;
        if (absent && scope && interceptScope) {
            try { IrisScopePipelineCompat.class.getMethod("noteShadowResolutionIntercepted").invoke(null); }
            catch (NoSuchMethodException ignored) { /* red baseline has no hook receipt */ }
            catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        pipeline = pipelinesPerDimension.computeIfAbsent(id, k -> new Object());
        if (scope && failAfterScopeSwitch) throw new IllegalStateException("fixture failure after current pipeline changed");
        return pipeline;
    }
}
