package com.tacz.guns.client.render.scope;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.tacz.guns.GunMod;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector4f;

/**
 * 瞄具「目镜掩码」的离屏渲染目标。
 *
 * <h2>它要解决什么</h2>
 * 上游 1.21.1 用 stencil 做「镜身只在目镜圆<b>之外</b>绘制」：
 * <pre>
 * renderOcularStencil(...)              // 用 ocular 几何本身写模板值
 *     colorMask(false,false,false,false);  //   只写模板、不写颜色
 * scope_body: stencilFunc(GL_EQUAL, 0)  // 只在目镜【没盖到】的地方画镜身
 * </pre>
 * 注意裁剪区域是<b>目镜几何的屏幕投影</b>，不是某个几何圆
 * （r46 就是把这里搞错了：画了个固定在屏幕中心的圆，导致擦掉整个瞄具主体）。
 *
 * <p>26.2 的渲染抽象层（含 Vulkan 后端）完全没有 stencil，
 * 等价做法是把 {@code ocular} 单独渲染到一张离屏纹理当作掩码，
 * 再让镜身的 shader 采样它决定 discard。本类负责那张纹理的生命周期。</p>
 *
 * <h2>进度</h2>
 * <ul>
 *   <li><b>Step 1（已 PASS）</b>：建 target、清成纯红、blit 到屏幕角落。
 *       证明了「离屏 target 能建、能清、纹理能被采样回屏幕」。
 *       那次的清屏方法已随本轮删除 —— 目标达成即退场，不留死代码。</li>
 *   <li><b>Step 2-probe（已 PASS）</b>：在<b>阶段边界</b>开一个指向本 target 的
 *       空 render pass 并清成纯绿，验证「跨 OutputTarget 的 pass 切换在阶段边界
 *       是否安全」—— 这是 r51 撞上 {@code VK_ERROR_DEVICE_LOST} 之后
 *       唯一没被单独验过的假设。实测通过，探针已删除。</li>
 *   <li><b>Step 2（当前）</b>：由 {@link ScopeMaskRenderer} 在同一时机
 *       把当帧所有目镜几何画进本 target。预览块里应出现
 *       <b>随枪移动的白色形状</b> —— 这一步验证整个方案的核心假设：
 *       <b>裁剪区域 = 目镜几何的屏幕投影</b>。</li>
 * </ul>
 *
 * <p>为什么要拆得这么碎：沙盒里既无法编译也无法看画面，掩码类 bug 通常表现为
 * 「全黑」或「全没」，很难区分是哪一环坏的。每一步都设计成<b>肉眼可判定</b>，
 * 后续步骤才有可信的基准。</p>
 */
public final class ScopeMaskTarget {

    /** 掩码分辨率相对主帧缓冲的缩放。1.0 = 等分辨率。 */
    private static final float SCALE = 1.0f;

    @Nullable
    private static TextureTarget target;
    private static int lastWidth = -1;
    private static int lastHeight = -1;

    /** 一旦出过错就永久停用，避免每帧刷屏或反复抛异常。 */
    private static boolean failed = false;

    private ScopeMaskTarget() {
    }

    /**
     * Called at the start of GameRenderer.extract, before this frame's render types
     * are prepared. PreparedRenderType snapshots the view, so retargeting after
     * prepareFrame is too late. Avoid allocating until a scope has needed a target.
     *
     * @return whether the preceding frame's mask pixels are still in the current
     *         target. A replacement is cleared, not a copy of the old mask.
     */
    public static boolean beginFrame() {
        if (failed || target == null) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        int w = Math.max(1, (int) (mc.getWindow().getWidth() * SCALE));
        int h = Math.max(1, (int) (mc.getWindow().getHeight() * SCALE));
        if (w != lastWidth || h != lastHeight) {
            replaceTarget(w, h);
            return false;
        }
        return true;
    }

    /**
     * Returns this frame's target, lazily creating the first one if needed. A resize
     * observed after beginFrame is deferred until the next frame: replacing it here
     * would invalidate views already captured by prepareFrame. The mask may therefore
     * use the preceding dimensions for one frame if the window changes mid-frame.
     */
    @Nullable
    public static TextureTarget getOrCreate() {
        if (failed) {
            return null;
        }
        if (target != null) {
            return target;
        }
        Minecraft mc = Minecraft.getInstance();
        int w = Math.max(1, (int) (mc.getWindow().getWidth() * SCALE));
        int h = Math.max(1, (int) (mc.getWindow().getHeight() * SCALE));
        return replaceTarget(w, h);
    }

    @Nullable
    private static TextureTarget replaceTarget(int w, int h) {
        TextureTarget next = null;
        try {
            // Prepare a complete, defined replacement before changing the registered
            // handle. New GPU texture contents are not guaranteed to start at zero.
            next = new TextureTarget("tacz_scope_mask", w, h, GpuFormat.RGBA8_UNORM, null);
            GpuTexture color = next.getColorTexture();
            GpuTextureView view = next.getColorTextureView();
            if (color == null || view == null) {
                throw new IllegalStateException("Scope mask color texture or view is missing");
            }
            RenderSystem.getDevice().createCommandEncoder().clearColorTexture(
                    color, new Vector4f(0f, 0f, 0f, 1f));
            // No fallible target getters during publication: a failure before this
            // point leaves the old target and registered wrapper untouched.
            ScopeMaskTextureHandle.retarget(color, view);
        } catch (Exception e) {
            failed = true;
            // Do not close the previous target here: a registered handle or a queued
            // render type may still reference it. Hide it from new mask selections and
            // retain this one allocation until the owner can safely close it.
            if (next != null) {
                try {
                    next.destroyBuffers();
                } catch (Exception cleanupFailure) {
                    e.addSuppressed(cleanupFailure);
                }
            }
            GunMod.LOGGER.error("[TACZ Scope] Failed to create scope mask target; feature disabled.", e);
            return null;
        }

        TextureTarget previous = target;
        target = next;
        lastWidth = w;
        lastHeight = h;
        if (previous != null) {
            try {
                previous.destroyBuffers();
            } catch (Exception e) {
                // Never tear down the new registered view in response to a failure
                // while retiring the old one. The old resources may remain allocated.
                GunMod.LOGGER.warn("[TACZ Scope] Could not fully release the previous mask target.", e);
            }
        }
        return next;
    }

    /** 当前 target 是否可用（供调试叠加层判断要不要画）。 */
    public static boolean isAvailable() {
        return !failed && target != null;
    }

    @Nullable
    public static RenderTarget current() {
        return failed ? null : target;
    }

    /**
     * 资源释放。目前没有接到任何生命周期回调上，留作后续 Step 使用。
     * The caller must ensure no registered or prepared draw can use this view afterwards.
     */
    public static void close() {
        if (target != null) {
            try {
                target.destroyBuffers();
            } catch (Exception ignored) {
                // 关闭失败没有补救手段，忽略即可
            }
            target = null;
        }
        lastWidth = -1;
        lastHeight = -1;
    }
}
