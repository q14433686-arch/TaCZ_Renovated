package com.tacz.guns.client.resource.pojo.display.attachment;

import com.google.common.collect.Maps;
import com.google.gson.annotations.SerializedName;
import com.tacz.guns.client.resource.pojo.display.SoundData;
import com.tacz.guns.client.resource.pojo.display.IDisplay;
import com.tacz.guns.client.resource.pojo.display.LaserConfig;
import com.tacz.guns.client.resource.pojo.display.gun.TextShow;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Map;

public class AttachmentDisplay implements IDisplay {
    @SerializedName("laser")
    private LaserConfig laserConfig;

    @SerializedName("slot")
    private Identifier slotTextureLocation;

    @SerializedName("model")
    private Identifier model;

    @SerializedName("texture")
    private Identifier texture;

    @SerializedName("lod")
    @Nullable
    private AttachmentLod attachmentLod;

    @SerializedName("adapter")
    @Nullable
    private String adapterNodeName;

    @SerializedName("show_muzzle")
    private boolean showMuzzle = false;
    @SerializedName("muzzle_flash_offset")
    private float muzzleFlashOffset;
    public float getMuzzleFlashOffset() {
        return Float.isFinite(muzzleFlashOffset) && muzzleFlashOffset >= 0 ? muzzleFlashOffset : 0;
    }

    @SerializedName("show_mount")
    private boolean showMount = true;

    @SerializedName("text_show")
    private Map<String, TextShow> textShows = Maps.newHashMap();

    @SerializedName("zoom")
    @Nullable
    private float[] zoom;

    @SerializedName("views")
    @Nullable
    private int[] views;

    @SerializedName("scope")
    private boolean isScope = false;

    @SerializedName("scope_lens")
    private ScopeLensConfig scopeLens = new ScopeLensConfig();

    public ScopeLensConfig getScopeLens() { return scopeLens; }

    @SerializedName("sight")
    private boolean isSight = false;

    @SerializedName("fov")
    private float fov = 70;
    /** 非开镜时瞄准镜在视图里的额外抬高（基岩模型单位 /16）。 */
    @SerializedName("idle_scope_height_adjust")
    private float idleScopeHeightAdjust;

    @SerializedName("views_fov")
    @Nullable
    private float[] viewsFov;

    @SerializedName("sounds")
    private Map<String, SoundData> sounds = Maps.newHashMap();

    /** How a variant replaces the base attachment: {@code replace} (default) or {@code overlay}. */
    @SerializedName("mode")
    private String variantMode = "replace";

    /** Optional mount-space offset for refit option previews; null means "use the slot". */
    @SerializedName("mount_offset")
    @Nullable
    private Vector3f mountOffset;

    public Identifier getSlotTextureLocation() {
        return slotTextureLocation;
    }

    public Identifier getModel() {
        return model;
    }

    public Identifier getTexture() {
        return texture;
    }

    @Nullable
    public AttachmentLod getAttachmentLod() {
        return attachmentLod;
    }

    @Nullable
    public String getAdapterNodeName() {
        return adapterNodeName;
    }

    public boolean isShowMuzzle() {
        return showMuzzle;
    }

    public boolean isShowMount() {
        return showMount;
    }

    public Map<String, TextShow> getTextShows() {
        return textShows;
    }

    @Nullable
    public float[] getZoom() {
        return zoom;
    }

    @Nullable
    public int[] getViews() {
        return views;
    }

    public boolean isScope() {
        return isScope;
    }

    public boolean isSight() {
        return isSight;
    }

    public float getIdleScopeHeightAdjust() {
        return Float.isFinite(idleScopeHeightAdjust) ? idleScopeHeightAdjust : 0;
    }

    public float getFov() {
        return fov;
    }

    @Nullable
    public float[] getViewsFov() {
        return viewsFov;
    }

    public Map<String, Identifier> getSounds() {
        return sounds == null ? null : Maps.transformValues(sounds, SoundData::getSound);
    }

    /** 音效名 → 完整音效配置（含 volume/pitch 与随机范围）。 */
    public Map<String, SoundData> getSoundData() {
        return sounds;
    }

    @Nullable
    public LaserConfig getLaserConfig() {
        return laserConfig;
    }

    /** Never null: a missing or blank mode means the donor default {@code replace}. */
    public String getVariantMode() {
        return variantMode == null || variantMode.isBlank() ? "replace" : variantMode;
    }

    /** A non-finite offset is treated as absent so it cannot push a preview to infinity. */
    @Nullable
    public Vector3f getMountOffset() {
        return mountOffset != null && mountOffset.isFinite() ? mountOffset : null;
    }

    @Override
    public void init() {
        if (scopeLens == null) scopeLens = new ScopeLensConfig();
        scopeLens.init();
        if (slotTextureLocation != null) {
            slotTextureLocation = converter.idToFile(slotTextureLocation);
        }
        if (texture != null) {
            texture = converter.idToFile(texture);
        }
        if (attachmentLod != null && attachmentLod.modelTexture != null) {
            attachmentLod.modelTexture = converter.idToFile(attachmentLod.modelTexture);
        }
    }
}
