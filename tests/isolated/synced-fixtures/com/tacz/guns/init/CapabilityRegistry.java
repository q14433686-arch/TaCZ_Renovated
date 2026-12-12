package com.tacz.guns.init;
import com.tacz.guns.entity.sync.core.DataHolder;
import java.util.function.Supplier;
import net.neoforged.neoforge.attachment.AttachmentType;
/** Attachment registry substitute; does not run NeoForge registration or automatic copying. */
public final class CapabilityRegistry {
    public static final String DATA_HOLDER_PATH = "synced_entity_data";
    private static final AttachmentType<DataHolder> TYPE = new AttachmentType<>(DataHolder::new);
    public static final Supplier<AttachmentType<DataHolder>> DATA_HOLDER = () -> TYPE;
}
