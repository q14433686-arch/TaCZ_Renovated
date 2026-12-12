package net.irisshaders.iris;
import net.irisshaders.iris.pipeline.PipelineManager;
import net.irisshaders.iris.shaderpack.materialmap.NamespacedId;
public final class Iris {
    public static PipelineManager manager = new PipelineManager();
    public static NamespacedId dimension;
    public static PipelineManager getPipelineManager() { return manager; }
    public static NamespacedId getCurrentDimension() { return dimension; }
}
