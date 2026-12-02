package com.tacz.guns.api.item.builder;

import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.HashMap;
import java.util.Map;

/** Registry/item double; the request handler and OEM checks under test are production code. */
public final class AttachmentItemBuilder {
    public static final Map<Identifier, AttachmentType> PART_TYPES = new HashMap<>();
    public static final Map<Identifier, Integer> PART_SORTS = new HashMap<>();
    public static Identifier substitute;
    public static int count = 1;
    private static final Part PART = new Part();
    private Identifier id;
    public static AttachmentItemBuilder create() { return new AttachmentItemBuilder(); }
    public AttachmentItemBuilder setId(Identifier id) { this.id = id; return this; }
    public ItemStack build() {
        ItemStack result = new ItemStack(PART, count);
        result.attachmentId = substitute == null ? id : substitute;
        return result;
    }
    private static final class Part extends Item implements IAttachment {
        @Override public AttachmentType getType(ItemStack stack) {
            return PART_TYPES.getOrDefault(stack.attachmentId, AttachmentType.NONE);
        }
        @Override public Identifier getAttachmentId(ItemStack stack) { return stack.attachmentId; }
    }
}
