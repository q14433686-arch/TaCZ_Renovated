package com.mojang.renderpearl.api.pipeline;

public class RenderPassLayout {
    public Subpass subpass(int index) { return new Subpass(index); }
    public static final class Subpass {
        private final int index;
        Subpass(int index) { this.index = index; }
    }
}