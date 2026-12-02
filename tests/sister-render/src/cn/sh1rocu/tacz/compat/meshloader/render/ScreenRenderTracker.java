package cn.sh1rocu.tacz.compat.meshloader.render;

/**
 * 渲染夹具里的追踪器替身。
 *
 * <p>26.2 实装用<b>深度计数</b>（{@code extractDepth}）：子类覆写
 * {@code extractRenderState} 并调用 {@code super} 时，super 的 RETURN 先到，
 * 布尔会被提前清零，外层剩余的提取阶段就漏了。替身必须与之一致，否则
 * 「嵌套作用域仍然有效」这类断言在生产里成立、在夹具里却测不出来。</p>
 *
 * <p>名字同理改成 26.2 的 {@code isExtractingScreen()}（旧的
 * {@code isRenderingScreen()} 是把「菜单开着」当判据，正是上游实机掉帧事故的成因）。</p>
 */
public final class ScreenRenderTracker {
    private static int extractDepth;

    private ScreenRenderTracker() { }

    public static boolean isExtractingScreen() { return extractDepth > 0; }

    public static void beginExtract() { extractDepth++; }

    public static void endExtract() {
        if (extractDepth > 0) {
            extractDepth--;
        }
    }

    /** 夹具用的整体开关：一次 set 等价于「进入/退出一次提取」。 */
    public static void setActive(boolean active) {
        if (active) {
            beginExtract();
        } else {
            endExtract();
        }
    }
}
