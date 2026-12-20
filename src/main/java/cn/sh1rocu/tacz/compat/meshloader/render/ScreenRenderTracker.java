package cn.sh1rocu.tacz.compat.meshloader.render;

/**
 * 「此刻是否正在 Screen 的 extract 阶段内部」的追踪器。
 *
 * <h2>为什么不能用 {@code minecraft.screen != null}</h2>
 *
 * <p>菜单开着不代表此刻正在提取 GUI；世界提取也会在菜单打开时运行。
 * 本仓在 {@code ScreenExtractMixin} 中包围 final 的 screen 提取入口，
 * 而不是包围可能仅由子类局部调用的基类实现。该入口包含背景、虚方法调用和
 * 延迟元素提取；NeoForge 外层的 ScreenEvent Pre/Post 不在这个 Screen 级窗口内。
 * 常规 {@code Gui.extractRenderState} 的外层作用域还覆盖这些事件和 HUD；
 * {@code RenderDistance.isGuiRender()} 同时识别这两种提取及稍后的 GUI 绘制，
 * 不使用会泄漏到世界阶段的 100ms 时间窗。</p>
 *
 * <p>作用域采用深度计数并用 finally 收尾，以支持真正的嵌套调用和异常。
 * GUI 的 PIP/物品绘制可能晚于提取，不能仅靠本追踪器判断。</p>
 *
 * <p>它挡住的事故是关 PR #33 的复刻版：Screen 内嵌 3D 预览的 submit 若落进世界表，
 * 要么被世界投影画到错误位置，要么因世界 pass 已消费而整层消失。</p>
 *
 * <p>移植自 VellEagle/TacZMeshLoader 1.21.1_fabric (GPL-3.0)，事件窗口按
 * 26.2 + NeoForge/mixin 适配。</p>
 */
public final class ScreenRenderTracker {

    private static int extractDepth = 0;

    private ScreenRenderTracker() {
    }

    /** 此刻是否正在 Screen 的 extract 阶段内部（而不是「有菜单开着」）。 */
    public static boolean isExtractingScreen() {
        return extractDepth > 0;
    }

    /** 由 {@code ScreenExtractMixin} 在 final Screen 提取入口之前调用。 */
    public static void beginExtract() {
        extractDepth++;
    }

    /** 由 {@code ScreenExtractMixin} 的 finally 调用，异常时也必须配对。 */
    public static void endExtract() {
        if (extractDepth > 0) {
            extractDepth--;
        }
    }
}
