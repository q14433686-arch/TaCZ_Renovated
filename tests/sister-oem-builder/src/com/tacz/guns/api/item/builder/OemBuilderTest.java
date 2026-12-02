package com.tacz.guns.api.item.builder;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.api.item.gun.GunItemManager;
import com.tacz.guns.crafting.result.RawGunTableResult;
import com.tacz.guns.init.ModItems;
import com.tacz.guns.resource.pojo.data.recipe.GunResult;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.BuiltInAttachment;
import com.tacz.guns.util.DefaultGunAttachments;
import com.tacz.guns.util.VirtualOemAttachment;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/** Production builders and OEM marker, with detached item-component and registry doubles. */
public final class OemBuilderTest {
    private static final Identifier RIFLE = id("rifle");
    private static final Identifier OTHER = id("other");
    private static final Identifier SCOPE = id("scope_default");
    private static final Identifier SCOPE_ALT = id("scope_alternate");
    private static final Identifier MAG = id("mag_default");
    private static final Identifier MUZZLE = id("muzzle_display");
    private static final Identifier UNDECLARED = id("not_declared");

    private static Identifier id(String path) { return Identifier.parse("fixture:" + path); }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }

    private static final class Part implements IAttachment {
        Identifier substitute;
        @Override public void setAttachmentId(ItemStack stack, Identifier id) { stack.partId = substitute == null ? id : substitute; }
        @Override public Identifier getAttachmentId(ItemStack stack) { return stack.partId; }
        @Override public AttachmentType getType(ItemStack stack) {
            return TimelessAPI.PARTS.getOrDefault(stack.partId, AttachmentType.NONE);
        }
    }

    private static final class Gun extends AbstractGunItem {
        final EnumSet<AttachmentType> blocked = EnumSet.noneOf(AttachmentType.class);
        Identifier blockedId;
        boolean stripMarker, wrongCount, wrongGunCount, throwAfterWrite, noOp, preload;
        boolean mutatePartInCheck, mutateGunInCheck, throwInCheck;
        @Override public void setGunId(ItemStack stack, Identifier id) {
            stack.gunId = id;
            if (preload) {
                ItemStack scope = AttachmentItemBuilder.create().setId(SCOPE_ALT).build();
                stack.parts.put(AttachmentType.SCOPE, scope);
            }
        }
        @Override public void setFireMode(ItemStack stack, FireMode mode) { stack.mode = mode; }
        @Override public void setCurrentAmmoCount(ItemStack stack, int count) { stack.ammo = count; }
        @Override public void setBulletInBarrel(ItemStack stack, boolean chambered) { stack.chamber = chambered; }
        @Override public void setHeatAmount(ItemStack stack, float heat) { stack.heat = heat; }
        @Override public boolean allowAttachmentType(ItemStack gun, AttachmentType type) {
            return type != AttachmentType.NONE && !blocked.contains(type);
        }
        @Override public boolean allowAttachment(ItemStack gun, ItemStack part) {
            if (mutatePartInCheck) part.virtualOem = false;
            if (mutateGunInCheck) gun.ammo = 99;
            if (throwInCheck) throw new IllegalStateException("addon predicate failed");
            return !part.partId.equals(blockedId);
        }
        @Override public ItemStack getAttachment(ItemStack gun, AttachmentType type) {
            return gun.parts.getOrDefault(type, ItemStack.EMPTY);
        }
        @Override public void installAttachment(ItemStack gun, ItemStack part) {
            if (noOp) return;
            AttachmentType type = ((IAttachment) part.getItem()).getType(part);
            ItemStack stored = part.copy();
            if (stripMarker) stored.virtualOem = false;
            if (wrongCount) stored.setCount(2);
            gun.parts.put(type, stored);
            if (wrongGunCount) gun.setCount(gun.getCount() + 1);
            if (throwAfterWrite) throw new IllegalStateException("addon setter failed after write");
        }
    }

    private static EnumMap<AttachmentType, Identifier> selection(AttachmentType type, Identifier id) {
        EnumMap<AttachmentType, Identifier> result = new EnumMap<>(AttachmentType.class);
        result.put(type, id);
        return result;
    }

    private static ItemStack part(ItemStack gun, AttachmentType type) {
        return ((Gun) gun.getItem()).getAttachment(gun, type);
    }

    public static void main(String[] args) {
        Gun gun = new Gun();
        ModItems.MODERN_KINETIC_GUN.item = gun;
        Part attachmentItem = new Part();
        ModItems.ATTACHMENT.item = attachmentItem;
        GunItemManager.gun = gun;
        TimelessAPI.PARTS.put(SCOPE, AttachmentType.SCOPE);
        TimelessAPI.PARTS.put(SCOPE_ALT, AttachmentType.SCOPE);
        TimelessAPI.PARTS.put(MAG, AttachmentType.EXTENDED_MAG);
        TimelessAPI.PARTS.put(MUZZLE, AttachmentType.MUZZLE);
        TimelessAPI.PARTS.put(UNDECLARED, AttachmentType.SCOPE);
        CommonGunIndex index = new CommonGunIndex();
        index.data.options.put(AttachmentType.SCOPE,
                new BuiltInAttachment(List.of(SCOPE, SCOPE_ALT), SCOPE, SCOPE_ALT, false));
        index.data.options.put(AttachmentType.EXTENDED_MAG,
                new BuiltInAttachment(List.of(MAG), MAG, null, true));
        // Legacy string: empty-slot display only, never an initial installation.
        index.data.options.put(AttachmentType.MUZZLE,
                new BuiltInAttachment(List.of(MUZZLE), null, MUZZLE, false));
        TimelessAPI.GUNS.put(RIFLE, index);

        Map<AttachmentType, Identifier> defaults = DefaultGunAttachments.defaults(RIFLE);
        check(defaults.equals(Map.of(AttachmentType.SCOPE, SCOPE, AttachmentType.EXTENDED_MAG, MAG))
                        && DefaultGunAttachments.defaults(OTHER).isEmpty() && DefaultGunAttachments.defaults(null).isEmpty(),
                "only explicitly configured defaults are selected");
        check(!VirtualOemAttachment.isAllowedVirtualOem(RIFLE, UNDECLARED, AttachmentType.SCOPE)
                        && !VirtualOemAttachment.isAllowedVirtualOem(RIFLE, SCOPE, AttachmentType.NONE),
                "undeclared IDs and NONE are never virtual options");
        VirtualOemAttachment.mark(ItemStack.EMPTY);
        check(!VirtualOemAttachment.isMarked(ItemStack.EMPTY), "marking EMPTY cannot create a virtual item");

        ItemStack legacy = GunItemBuilder.create().setId(RIFLE).build();
        check(legacy.parts.isEmpty(), "ordinary existing builder calls do not opt in");
        ItemStack built = GunItemBuilder.create().withDefaultAttachments().setId(RIFLE)
                .setCount(2).setAmmoCount(12).setFireMode(FireMode.SEMI).setAmmoInBarrel(true).build();
        check(built.getCount() == 2 && built.gunId.equals(RIFLE) && built.mode == FireMode.SEMI
                        && built.ammo == 12 && built.chamber && part(built, AttachmentType.MUZZLE).isEmpty(),
                "default copying preserves gun data and never installs a legacy display");
        check(part(built, AttachmentType.SCOPE).partId.equals(SCOPE)
                        && part(built, AttachmentType.EXTENDED_MAG).partId.equals(MAG)
                        && VirtualOemAttachment.isMarked(part(built, AttachmentType.SCOPE))
                        && VirtualOemAttachment.isMarked(part(built, AttachmentType.EXTENDED_MAG))
                        && part(built, AttachmentType.SCOPE).getCount() == 1,
                "default parts are single marked virtual items even when their icon is hidden");
        ItemStack forced = GunItemBuilder.create().setId(RIFLE).withDefaultAttachments()
                .setAmmoCount(7).setHeatData(true).forceBuild();
        check(forced.ammo == 7 && VirtualOemAttachment.isMarked(part(forced, AttachmentType.SCOPE)),
                "forceBuild also preserves opt-in defaults");
        check(GunItemBuilder.create().setId(OTHER).withDefaultAttachments().build().isEmpty()
                        && GunItemBuilder.create().setId(OTHER).withDefaultAttachments().forceBuild().parts.isEmpty(),
                "unknown gun indexes cannot produce virtual items");

        ItemStack physical = GunItemBuilder.create().setId(RIFLE).withDefaultAttachments()
                .putAttachment(AttachmentType.SCOPE, SCOPE_ALT).build();
        check(part(physical, AttachmentType.SCOPE).partId.equals(SCOPE_ALT)
                        && !VirtualOemAttachment.isMarked(part(physical, AttachmentType.SCOPE))
                        && VirtualOemAttachment.isMarked(part(physical, AttachmentType.EXTENDED_MAG)),
                "an explicit physical recipe attachment takes precedence over the default");
        RawGunTableResult raw = new RawGunTableResult("gun", RIFLE, 1);
        ItemStack recipeDefault = RawGunTableResult.init(raw).getResult();
        check(VirtualOemAttachment.isMarked(part(recipeDefault, AttachmentType.SCOPE))
                        && VirtualOemAttachment.isMarked(part(recipeDefault, AttachmentType.EXTENDED_MAG)),
                "the production raw gun recipe result opts in to pack defaults");
        GunResult recipeExtras = new GunResult();
        recipeExtras.ammoCount = 4;
        recipeExtras.attachments.put(AttachmentType.SCOPE, SCOPE_ALT);
        raw.setExtraData(recipeExtras);
        ItemStack recipeOverride = RawGunTableResult.init(raw).getResult();
        check(recipeOverride.ammo == 4 && part(recipeOverride, AttachmentType.SCOPE).partId.equals(SCOPE_ALT)
                        && !VirtualOemAttachment.isMarked(part(recipeOverride, AttachmentType.SCOPE))
                        && VirtualOemAttachment.isMarked(part(recipeOverride, AttachmentType.EXTENDED_MAG)),
                "raw recipe physical attachments override the corresponding virtual default");
        EnumMap<AttachmentType, Identifier> choices = selection(AttachmentType.SCOPE, SCOPE_ALT);
        GunItemBuilder choiceBuilder = GunItemBuilder.create().setId(RIFLE).withDefaultAttachments()
                .putAllVirtualAttachment(choices);
        choices.put(AttachmentType.SCOPE, UNDECLARED);
        ItemStack chosen = choiceBuilder.build();
        check(part(chosen, AttachmentType.SCOPE).partId.equals(SCOPE_ALT)
                        && VirtualOemAttachment.isMarked(part(chosen, AttachmentType.SCOPE)),
                "explicit virtual choices are copied, validated and marked");
        ItemStack invalid = GunItemBuilder.create().setId(RIFLE).withDefaultAttachments()
                .putAllVirtualAttachment(selection(AttachmentType.SCOPE, UNDECLARED)).build();
        check(part(invalid, AttachmentType.SCOPE).isEmpty()
                        && VirtualOemAttachment.isMarked(part(invalid, AttachmentType.EXTENDED_MAG)),
                "an undeclared override is rejected rather than silently replaced by a default");

        TimelessAPI.PARTS.put(SCOPE, AttachmentType.EXTENDED_MAG);
        ItemStack wrongType = GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().build();
        check(part(wrongType, AttachmentType.SCOPE).isEmpty(), "a mismatched attachment-index type is rejected");
        TimelessAPI.PARTS.remove(SCOPE);
        check(part(GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().build(), AttachmentType.SCOPE).isEmpty(),
                "a missing attachment index cannot become a virtual part");
        TimelessAPI.PARTS.put(SCOPE, AttachmentType.SCOPE);
        gun.blocked.add(AttachmentType.SCOPE);
        check(part(GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().build(), AttachmentType.SCOPE).isEmpty(),
                "disallowed gun slots cannot receive virtual defaults");
        gun.blocked.clear(); gun.blockedId = SCOPE;
        check(part(GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().build(), AttachmentType.SCOPE).isEmpty(),
                "gun attachment matching is still enforced");
        gun.blockedId = null; gun.preload = true;
        ItemStack preloaded = GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().build();
        check(part(preloaded, AttachmentType.SCOPE).partId.equals(SCOPE_ALT)
                        && !VirtualOemAttachment.isMarked(part(preloaded, AttachmentType.SCOPE)),
                "a pre-existing attachment on a new addon gun is never overwritten by a default");
        gun.preload = false;
        attachmentItem.substitute = UNDECLARED;
        check(GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().build().parts.isEmpty(),
                "an attachment factory substituting a different ID cannot bypass the declaration");
        attachmentItem.substitute = null;

        gun.mutatePartInCheck = true;
        ItemStack checkedPart = GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().build();
        check(VirtualOemAttachment.isMarked(part(checkedPart, AttachmentType.SCOPE)),
                "a predicate receives a copy and cannot remove the validated part marker");
        gun.mutatePartInCheck = false; gun.mutateGunInCheck = true;
        ItemStack mutatedCheck = GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().setAmmoCount(5).build();
        check(mutatedCheck.parts.isEmpty() && mutatedCheck.ammo == 5,
                "a mutating attachment predicate cannot publish candidate gun changes");
        gun.throwInCheck = true;
        ItemStack throwingCheck = GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().setAmmoCount(5).build();
        check(throwingCheck.parts.isEmpty() && throwingCheck.ammo == 5,
                "a throwing predicate cannot contaminate the returned gun");
        gun.throwInCheck = false; gun.mutateGunInCheck = false;

        gun.stripMarker = true;
        ItemStack stripped = GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().setAmmoCount(5).build();
        check(stripped.parts.isEmpty() && stripped.ammo == 5,
                "a setter stripping the virtual marker cannot mint an unmarked physical part");
        gun.stripMarker = false; gun.wrongCount = true;
        check(GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().build().parts.isEmpty(),
                "a setter storing an unexpected count cannot publish a default");
        gun.wrongCount = false; gun.wrongGunCount = true;
        ItemStack expandedGun = GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().build();
        check(expandedGun.parts.isEmpty() && expandedGun.getCount() == 1,
                "a setter changing the gun stack count cannot publish its candidate");
        gun.wrongGunCount = false; gun.noOp = true;
        check(GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().build().parts.isEmpty(),
                "a no-op setter cannot publish a default");
        gun.noOp = false; gun.throwAfterWrite = true;
        ItemStack thrown = GunItemBuilder.create().setId(RIFLE).withDefaultAttachments().setAmmoCount(5).build();
        check(thrown.parts.isEmpty() && thrown.ammo == 5,
                "a setter throwing after a component write cannot publish the candidate copy");
        gun.throwAfterWrite = false;

        System.out.println("Production OEM default builders and marker tests passed against component stubs");
    }
}
