package com.tacz.guns.init;

import com.tacz.guns.GunMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, GunMod.MOD_ID);

    public static final DeferredHolder<Attribute, Attribute> BULLET_RESISTANCE = ATTRIBUTES.register(
            "bullet_resistance",
            () -> new RangedAttribute("attribute.name.tacz.bullet_resistance", 0.0D, 0.0D, 1.0D).setSyncable(true)
    );

    static {
        // Fabric uses tacz:tacz.bullet_resistance. Preserve this line's existing
        // canonical ID while letting registry lookups resolve the sister ID.
        ATTRIBUTES.addAlias(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "tacz.bullet_resistance"),
                BULLET_RESISTANCE.getId());
    }
}
