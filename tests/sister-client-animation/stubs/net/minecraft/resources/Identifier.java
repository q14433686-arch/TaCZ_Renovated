package net.minecraft.resources;

/**
 * 【隔离测试桩】{@code net.minecraft.resources.Identifier} 的最小替身。
 *
 * <p>本仓 26.2 的 {@code sister-client-animation} 编译任务 classpath 为空（只编纯逻辑源码
 * + 桩），而 {@code AnimationParticleEvent} 只用 Identifier 的 {@code toString()}
 * 参与指纹计算，因此这里只需要把它原样打出来。真正的 Identifier 不做任何解析/校验，
 * 所以<b>不能</b>把这个桩当行为参考。</p>
 */
public final class Identifier {
    private final String value;

    private Identifier(String value) {
        this.value = value;
    }

    public static Identifier parse(String value) {
        return new Identifier(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
