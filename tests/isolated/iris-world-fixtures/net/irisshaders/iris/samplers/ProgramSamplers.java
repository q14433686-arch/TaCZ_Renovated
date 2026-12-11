package net.irisshaders.iris.samplers;
import java.util.*;
import net.irisshaders.iris.gl.sampler.SamplerHolder.TextureBinding;
public class ProgramSamplers {
    public Set<String> declarations = new HashSet<>();
    public final Map<String, TextureBinding> samplers = new LinkedHashMap<>();
    public String reject;
    public boolean hasSampler(String name) { return declarations.contains(name); }
    public Map<String, TextureBinding> getSamplers() { return samplers; }
    public boolean addDrawTextureSampler(TextureBinding binding, boolean fallback, String... names) {
        if (fallback || Objects.equals(reject, names[0])) return false;
        for (String name : names) if (hasSampler(name)) samplers.put(name, binding);
        return true;
    }
}
