package com.mojang.blaze3d.pipeline;
public final class BindGroupLayout {
    public static Builder builder() { return new Builder(); }
    public static final class Builder {
        public Builder withSampler(String name) { return this; }
        public Builder withUniform(String name, UniformType type) { return this; }
        public BindGroupLayout build() { return new BindGroupLayout(); }
    }
}
