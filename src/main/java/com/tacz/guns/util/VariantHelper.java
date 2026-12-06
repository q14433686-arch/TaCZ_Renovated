package com.tacz.guns.util;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Per-stack variant selection; the pack index decides which variants are valid. */
public final class VariantHelper {
    private static final String KEY = "Variant";

    private VariantHelper() {
    }

    public static void setVariant(ItemStack part, Identifier id) {
        if (!part.isEmpty() && id != null) {
            ItemNbtUtils.updateTag(part, tag -> tag.putString(KEY, id.toString()));
        }
    }

    /** A malformed string is ignored instead of aborting, so a damaged stack cannot break refit. */
    @Nullable
    public static Identifier getVariant(ItemStack part) {
        if (part.isEmpty()) return null;
        return ItemNbtUtils.getTag(part).getString(KEY)
                .flatMap(text -> java.util.Optional.ofNullable(Identifier.tryParse(text)))
                .orElse(null);
    }

    public static boolean hasVariant(ItemStack part) {
        return getVariant(part) != null;
    }

    public static void removeVariant(ItemStack part) {
        if (!part.isEmpty()) ItemNbtUtils.updateTag(part, tag -> tag.remove(KEY));
    }
}
