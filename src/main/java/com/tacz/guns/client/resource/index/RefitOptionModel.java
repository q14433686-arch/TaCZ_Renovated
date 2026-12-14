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
 * One selectable refit option (variant or slot adapter).
 *
 * <p>The display is resolved once at index build time and the model lazily on first use. Each
 * option gets its <b>own</b> memoised model instance: the shared attachment model cache is keyed
 * by model path, so sight/scope flags and the active view group set here must not leak into
 * another option that happens to reference the same file.</p>
 */
public abstract class RefitOptionModel {
    protected final AttachmentDisplay display;
    private final Component name;
    private final Supplier<BedrockAttachmentModel> model;
    private final AtomicBoolean warmUpRequested = new AtomicBoolean();

    protected RefitOptionModel(@Nullable String name, AttachmentDisplay display) {
        Preconditions.checkArgument(display != null, "Missing refit option display");
        this.display = display;
        this.name = name == null ? Component.empty() : Component.translatable(name);
        this.model = Suppliers.memoize(() -> {
            try {
                var result = ClientAttachmentIndex.getOrLoadAttachmentModel(display.getModel());
                if (result != null) {
                    result.setIsScope(display.isScope());
                    result.setScopeLens(display.getScopeLens());
                    result.setIsSight(display.isSight());
                }
                return result;
            } catch (RuntimeException e) {
                // A broken option model must not take down the whole client index reload.
                GunMod.LOGGER.warn("Failed to load refit option model {}", display.getModel(), e);
                return null;
            }
        });
    }

    public Component getName() {
        return name;
    }

    @Nullable
    public BedrockAttachmentModel getModel() {
        return model.get();
    }

    @Nullable
    public Identifier getModelTexture() {
        return display.getTexture();
    }

    @Nullable
    public Vector3f getMountOffset() {
        return display.getMountOffset();
    }

    /** Off-thread model warm-up, requested at most once per option. */
    public void warmUp() {
        if (warmUpRequested.compareAndSet(false, true)) {
            ClientAssetLoadDispatcher.executor().execute(model::get);
        }
    }
}
