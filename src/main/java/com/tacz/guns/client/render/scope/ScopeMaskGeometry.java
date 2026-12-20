package com.tacz.guns.client.render.scope;

import com.tacz.guns.client.model.bedrock.BedrockCube;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * 当帧待写入掩码的目镜几何清单。
 *
 * <h2>为什么需要一个「收集器」而不是直接画</h2>
 * 26.2 的绘制是<b>两阶段</b>的：模型代码在 {@code submit} 里只做「提交」，
 * 真正的绘制发生在稍后的 {@code FeatureRenderDispatcher#renderAllFeatures}。
 * 而我们的掩码 pass 必须开在<b>阶段边界</b>（这是 r51 撞设备丢失后
 * 唯一被证实安全的时机，已由上一轮的空 pass 探针实测确认）。
 *
 * <p>两者时机不同，中间就需要一个存放处：
 * {@code BedrockAttachmentModel#submit} 往这里<b>登记</b>目镜几何，
 * 阶段边界的掩码 pass 再<b>取走并画掉</b>。
 *
 * <p>这也顺带满足了 vanilla 的用法约束 ——「<b>成批地</b>、在阶段边界切 target」。
 * 一帧里可能有多个瞄具（主手/副手、组合镜两组目镜），全部攒齐后一次画完，
 * 只开一个 pass。r51 正是因为每个瞄具各自触发一次 target 切换才崩的。
 *
 * <h2>坐标空间</h2>
 * 登记进来的矩阵是<b>已经乘好的完整模型矩阵</b>（含 PoseStack 根变换与整条父级链），
 * 与 {@code BedrockRenderSnapshot.DrawCommand#pose} 同一空间。
 * 顶点写入时只做 {@code pos/16 → mul(matrix)}，与
 * {@code BedrockCubeBox#compile} 的算法逐行一致，避免两条路径产生偏差。
 *
 * <h2>生命周期</h2>
 * 每帧 {@code clear()} 一次。**必须无条件清空**，哪怕掩码没画成 ——
 * 否则不开镜时会残留上一帧的几何，越积越多。
 */
public final class ScopeMaskGeometry {

    /**
     * 一批待写入掩码的立方体，连同它们共用的模型矩阵。
     *
     * @param pose  完整模型矩阵（已含根变换与父级链）
     * @param cubes 该矩阵下的立方体
     */
    public record Entry(Matrix4f pose, List<BedrockCube> cubes) {
        public Entry {
            // 防御性拷贝：BedrockPart 跨帧共享且会被动画改写，
            // 而本清单要活到阶段边界才消费，中途被改会画错位置。
            pose = new Matrix4f(pose);
            cubes = List.copyOf(cubes);
        }
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final List<Entry> RIMS = new ArrayList<>();
    /**
     * Whether this frame's mask should also clip the gun body, non-scope attachments and muzzle
     * flash. Low-power sight channels still need the mask for reticle containment, but upstream
     * renderSight leaves the sight/viewmodel body unmasked.
     */
    private static boolean viewmodelClipEnabled;
    // The mask may contain several render submissions. Never apply one display's sensor
    // to a different ocular (including a sight-only group in an overlay).
    private static @Nullable com.tacz.guns.client.resource.pojo.display.attachment.ScopeLensConfig lens;

    private ScopeMaskGeometry() {
    }

    public static void addRim(Matrix4f pose, List<BedrockCube> cubes) {
        if (!cubes.isEmpty()) RIMS.add(new Entry(pose, cubes));
    }

    public static List<Entry> rims() {
        return RIMS;
    }

    public static void finishOcular(int firstEntry, @Nullable com.tacz.guns.client.resource.pojo.display.attachment.ScopeLensConfig profile) {
        if (firstEntry == ENTRIES.size()) return;
        if (firstEntry == 0) lens = profile;
        else if (profile != lens) lens = null;
    }

    static @Nullable com.tacz.guns.client.resource.pojo.display.attachment.ScopeLensConfig lens() {
        return lens;
    }

    public static void add(Matrix4f pose, List<BedrockCube> cubes) {
        if (cubes.isEmpty()) {
            return;
        }
        ENTRIES.add(new Entry(pose, cubes));
    }

    public static List<Entry> entries() {
        return ENTRIES;
    }

    public static boolean isEmpty() {
        return ENTRIES.isEmpty();
    }

    /** Enables outside-mask clipping for the rest of this viewmodel submission (OR semantics). */
    public static void enableViewmodelClip() {
        viewmodelClipEnabled = true;
    }

    public static boolean isViewmodelClipEnabled() {
        return viewmodelClipEnabled;
    }

    public static void clear() {
        lens = null;
        ENTRIES.clear();
        RIMS.clear();
        viewmodelClipEnabled = false;
    }
}
