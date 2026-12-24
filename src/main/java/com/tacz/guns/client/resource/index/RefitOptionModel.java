package com.tacz.guns.client.resource.index;

import com.google.common.base.Preconditions;
import com.google.common.base.Suppliers;
import com.tacz.guns.GunMod;
import com.tacz.guns.client.model.BedrockAttachmentModel;
import com.tacz.guns.client.resource.ClientAssetLoadDispatcher;
import com.tacz.guns.client.resource.pojo.display.attachment.AttachmentDisplay;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * 1.2.0 变体·插槽簇：每个选项独立的 display 模型实例（视觉/瞄具标记不串到别的选项）。
 * 对齐姊妹 RefitOptionModel；差异：target 暂无 ScopeLensConfig / BedrockAttachmentModel#setScopeLens，
 * 未设 scopeLens（登记为差异）。
 */
public abstract class RefitOptionModel {
    protected final AttachmentDisplay display;
    private final Component name;
    private final Supplier<BedrockAttachmentModel> model;
    private final AtomicBoolean warmUpRequested = new AtomicBoolean();

    protected RefitOptionModel(String name, AttachmentDisplay display) {
        Preconditions.checkArgument(display != null, "Missing refit option display");
        this.display = display;
        this.name = name == null ? Component.empty() : Component.translatable(name);
        this.model = Suppliers.memoize(() -> {
            try {
                var result = ClientAttachmentIndex.getOrLoadAttachmentModel(display.getModel());
                if (result != null) {
                    result.setIsScope(display.isScope());
                    result.setIsSight(display.isSight());
                }
                return result;
            } catch (RuntimeException e) {
                GunMod.LOGGER.warn("Failed to load refit option model {}", display.getModel(), e);
                return null;
            }
        });
    }

    public Component getName() {
        return name;
    }

    public @Nullable BedrockAttachmentModel getModel() {
        return model.get();
    }

    public @Nullable Identifier getModelTexture() {
        return display.getTexture();
    }

    public @Nullable Vector3f getMountOffset() {
        return display.getMountOffset();
    }

    public void warmUp() {
        if (warmUpRequested.compareAndSet(false, true)) ClientAssetLoadDispatcher.executor().execute(model::get);
    }
}