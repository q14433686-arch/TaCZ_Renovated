package com.tacz.guns.resource.index;

import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.ICommonResourceProvider;
import com.tacz.guns.resource.filter.RecipeFilter;
import com.tacz.guns.resource.pojo.AttachmentVariantIndexPOJO;
import com.tacz.guns.resource.pojo.SlotAdapterIndexPOJO;
import com.tacz.guns.resource.pojo.data.attachment.AttachmentData;
import com.tacz.guns.resource.pojo.data.attachment.SlotAdapterData;
import com.tacz.guns.resource.pojo.data.attachment.VariantData;
import com.tacz.guns.resource.pojo.data.block.BlockData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.resource.pojo.data.recipe.TableRecipe;
import com.tacz.guns.util.SlotAdapterHelper;
import com.tacz.guns.util.VariantHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.luaj.vm2.LuaTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Production variant/slot-adapter indexes and helpers against in-memory resource doubles.
 *
 * <p>These classes are the ones the server uses to decide whether a refit option may be applied
 * and to decide whether an attachment fits a slot, so the tests below drive the real code.
 * Model loading, rendering and the network gate are not exercised here.</p>
 */
public final class RefitOptionIndexTest {
    private static final Identifier GUN = id("fixture:gun");
    private static final Identifier GUN_NO_ADAPTERS = id("fixture:gun_plain");
    private static final Identifier SCOPE = id("fixture:scope");
    private static final Identifier SCOPE_ALT = id("fixture:scope_alt");
    private static final Identifier SCOPE_TAG = id("fixture:scope_tags");
    private static final Identifier AWP_SCOPE = id("fixture:awp_scope");
    private static final Identifier LOW_SCOPE = id("adapter:slot/narrow_scope");
    // Adapter identities are ordinary attachment ids that appear as members of an `adapter/`
    // tag, exactly like the shipped riser adapters; the tag root is what gates the slot.
    private static final Identifier ADAPTER_ROOT = id("fixture:adapter/slot");
    private static final Identifier ADAPTER_GROUP = id("fixture:adapter/group");
    private static final Identifier WIDE_SCOPE = id("adapter:slot/wide_scope");
    private static final Identifier MUZZLE_ADAPTER = id("adapter:slot/wide_muzzle");
    private static final Identifier UNOFFERED = id("adapter:slot/not_in_tags");
    private static final Identifier GONE = id("adapter:slot/removed_by_pack");

    private static int checks;

    public static void main(String[] args) {
        Fixture fixture = new Fixture();
        fixture.registerAdapters();
        CommonAssetsManager.setProvider(fixture);

        variantIndexes(fixture);
        slotAdapterIndexes(fixture);
        slotAdapterSelection(fixture);
        variantSelection(fixture);
        staleSelections(fixture);

        System.out.println("Refit option index and helper tests passed (" + checks + " checks)");
    }

    private static void variantIndexes(Fixture fixture) {
        CommonAttachmentVariantIndex byId = CommonAttachmentVariantIndex.getInstance(
                variantPojo("fixture:variant/plain", "fixture:variant_data/plain", List.of(SCOPE), List.of()), fixture);
        yes(byId.appliesTo(SCOPE), "variant target list matches its attachment");
        no(byId.appliesTo(SCOPE_ALT), "variant target list is not a wildcard");
        no(byId.appliesTo(null), "null attachment never matches a variant");

        CommonAttachmentVariantIndex byTag = CommonAttachmentVariantIndex.getInstance(
                variantPojo("fixture:variant/tagged", "fixture:variant_data/tagged", List.of(), List.of(SCOPE_TAG)), fixture);
        yes(byTag.appliesTo(AWP_SCOPE), "variant target tag expands through attachment tags");
        yes(byTag.appliesTo(SCOPE_ALT), "variant target tag matches every member");
        no(byTag.appliesTo(GUN), "variant target tag does not match outside the tag");

        // sort is clamped, so a hostile pack value cannot reorder the whole list arbitrarily.
        CommonAttachmentVariantIndex clamped = CommonAttachmentVariantIndex.getInstance(
                variantPojo("fixture:variant/sorted", "fixture:variant_data/sorted", List.of(SCOPE), List.of(), -40), fixture);
        same(0, clamped.getSort(), "negative variant sort is clamped to zero");
        CommonAttachmentVariantIndex high = CommonAttachmentVariantIndex.getInstance(
                variantPojo("fixture:variant/high", "fixture:variant_data/high", List.of(SCOPE), List.of(), 1_000_000), fixture);
        same(65536, high.getSort(), "oversized variant sort is clamped");

        throwsIllegal(() -> CommonAttachmentVariantIndex.getInstance(
                variantPojo("fixture:variant/missing_data", "fixture:absent_data/variant", List.of(SCOPE), List.of()), fixture),
                "variant without its data file is rejected");
        throwsIllegal(() -> CommonAttachmentVariantIndex.getInstance(
                variantPojo(null, "fixture:variant_data/plain", List.of(SCOPE), List.of()), fixture),
                "variant without a display is rejected");
    }

    private static void slotAdapterIndexes(Fixture fixture) {
        CommonSlotAdapterIndex wide = CommonSlotAdapterIndex.getInstance(
                adapterPojo("fixture:adapter_display/wide", "fixture:adapter_data/wide", AttachmentType.SCOPE,
                        List.of(SCOPE_ALT.toString(), "#fixture:scope_tags"), 5), fixture);
        same(AttachmentType.SCOPE, wide.getSlot(), "adapter keeps its slot");
        same(5, wide.getSort(), "adapter keeps its sort");
        yes(wide.allowsAttachment(SCOPE_ALT), "adapter allows a literal id");
        yes(wide.allowsAttachment(AWP_SCOPE), "adapter allows a #tag member");
        no(wide.allowsAttachment(GUN), "adapter does not allow unrelated ids");
        no(wide.allowsAttachment(null), "null is never allowed");

        CommonSlotAdapterIndex malformed = CommonSlotAdapterIndex.getInstance(
                adapterPojo("fixture:adapter_display/malformed", "fixture:adapter_data/malformed", AttachmentType.SCOPE,
                        List.of("not a valid id", "#also not valid", "#fixture:missing_tag"), 0), fixture);
        no(malformed.allowsAttachment(SCOPE), "malformed entries never widen the slot");
        no(malformed.allowsAttachment(GUN), "unknown tag never widens the slot");

        throwsIllegal(() -> CommonSlotAdapterIndex.getInstance(
                adapterPojo("fixture:adapter_display/none", "fixture:adapter_data/none", AttachmentType.NONE,
                        List.of(SCOPE.toString()), 0), fixture),
                "an adapter must target a real slot");
        // DataType ordering is the wire contract: extended types must stay behind BLOCK_INDEX.
        for (var type : com.tacz.guns.resource.network.DataType.values()) {
            same(type.ordinal() > com.tacz.guns.resource.network.DataType.BLOCK_INDEX.ordinal(),
                    type.needsExtendedSchema(), "extended-schema classification of " + type);
        }
    }

    private static void slotAdapterSelection(Fixture fixture) {
        ItemStack gun = fixture.gunStack(GUN);
        List<Map.Entry<Identifier, CommonSlotAdapterIndex>> offered =
                SlotAdapterHelper.getAvailableSlotAdapters(gun, AttachmentType.SCOPE);
        same(2, offered.size(), "only SCOPE adapters reachable from the gun's allow tags are offered");
        same(LOW_SCOPE, offered.get(0).getKey(), "adapters are ordered by their pack sort");
        same(WIDE_SCOPE, offered.get(1).getKey(), "both compatible adapters are offered");
        same(1, SlotAdapterHelper.getAvailableSlotAdapters(gun, AttachmentType.MUZZLE).size(),
                "a different slot only offers its own adapters");

        ItemStack plain = fixture.gunStack(GUN_NO_ADAPTERS);
        yes(SlotAdapterHelper.getAvailableSlotAdapters(plain, AttachmentType.SCOPE).isEmpty(),
                "a gun without adapter tags offers none");

        // No selection: the gun's own allow list decides.
        yes(SlotAdapterHelper.allowsAttachment(gun, AttachmentType.SCOPE, SCOPE), "direct allow works");
        // Membership of the `adapter/` root only contributes the adapter ids themselves; an
        // attachment that only an adapter's allowed set mentions stays rejected until selected.
        no(SlotAdapterHelper.allowsAttachment(gun, AttachmentType.SCOPE, AWP_SCOPE),
                "an adapter-only attachment is rejected without a selection");
        no(SlotAdapterHelper.allowsAttachment(gun, AttachmentType.NONE, SCOPE), "NONE slot never allows");
        no(SlotAdapterHelper.allowsAttachment(gun, AttachmentType.SCOPE, null), "null attachment never allows");

        SlotAdapterHelper.setSlotAdapter(gun, AttachmentType.SCOPE, WIDE_SCOPE);
        same(WIDE_SCOPE, SlotAdapterHelper.getSlotAdapter(gun, AttachmentType.SCOPE), "selection is stored on the gun");
        same(WIDE_SCOPE, SlotAdapterHelper.getSelectedAvailableSlotAdapter(gun, AttachmentType.SCOPE),
                "an offered selection is effective");
        yes(SlotAdapterHelper.allowsAttachment(gun, AttachmentType.SCOPE, AWP_SCOPE), "adapter widens its slot");
        // The donor semantic is an override, not a union: a selected adapter decides the slot.
        no(SlotAdapterHelper.allowsAttachment(gun, AttachmentType.SCOPE, SCOPE),
                "a selected adapter overrides the root allow list");
        same(WIDE_SCOPE, SlotAdapterHelper.getEffectiveSlotAdapter(gun, AttachmentType.SCOPE, AWP_SCOPE),
                "the effective adapter is reported when it is what allowed the part");
        no(WIDE_SCOPE != null && SlotAdapterHelper.getEffectiveSlotAdapter(gun, AttachmentType.SCOPE, AWP_SCOPE) == null,
                "a widened attachment reports its adapter");

        SlotAdapterHelper.removeSlotAdapter(gun, AttachmentType.SCOPE);
        no(SlotAdapterHelper.getSlotAdapter(gun, AttachmentType.SCOPE) != null, "clearing removes the selection");
        yes(SlotAdapterHelper.allowsAttachment(gun, AttachmentType.SCOPE, SCOPE), "clearing restores the direct rule");
        no(SlotAdapterHelper.allowsAttachment(gun, AttachmentType.SCOPE, AWP_SCOPE),
                "clearing also removes the widened set");
    }

    private static void variantSelection(Fixture fixture) {
        ItemStack scope = fixture.attachmentStack(SCOPE);
        no(VariantHelper.hasVariant(scope), "a fresh attachment has no variant");
        VariantHelper.setVariant(scope, id("fixture:variant/plain"));
        same(id("fixture:variant/plain"), VariantHelper.getVariant(scope), "variant id round-trips through custom data");
        VariantHelper.removeVariant(scope);
        no(VariantHelper.hasVariant(scope), "removing the variant clears it");

        // A malformed stored value must read as "no variant", never throw mid-render.
        scope.customTag().putString("Variant", "Fixture:Not*AValidId");
        no(VariantHelper.hasVariant(scope), "a malformed stored variant is ignored");

        // Variants of another attachment must not be applied to this one.
        CommonAttachmentVariantIndex other = CommonAttachmentVariantIndex.getInstance(
                variantPojo("fixture:variant/muzzle_only", "fixture:variant_data/muzzle_only",
                        List.of(id("fixture:muzzle")), List.of()), fixture);
        no(other.appliesTo(SCOPE), "a variant scoped to another attachment does not apply");
    }

    private static void staleSelections(Fixture fixture) {
        ItemStack gun = fixture.gunStack(GUN);
        SlotAdapterHelper.setSlotAdapter(gun, AttachmentType.SCOPE, UNOFFERED);
        no(SlotAdapterHelper.getSelectedAvailableSlotAdapter(gun, AttachmentType.SCOPE) != null,
                "a selection that the pack no longer offers is not effective");
        no(SlotAdapterHelper.allowsAttachment(gun, AttachmentType.SCOPE, AWP_SCOPE),
                "a stale selection cannot keep a slot widened");
        yes(SlotAdapterHelper.allowsAttachment(gun, AttachmentType.SCOPE, SCOPE),
                "a stale selection falls back to the gun's own rule");

        // A selection whose index disappeared entirely (pack removed) behaves the same way.
        SlotAdapterHelper.setSlotAdapter(gun, AttachmentType.SCOPE, GONE);
        no(SlotAdapterHelper.getSelectedAvailableSlotAdapter(gun, AttachmentType.SCOPE) != null,
                "a removed adapter is not effective");

        ItemStack plain = fixture.gunStack(GUN_NO_ADAPTERS);
        no(SlotAdapterHelper.getSelectedAvailableSlotAdapter(plain, AttachmentType.SCOPE) != null,
                "a gun with no adapter tags reports no selection");
        SlotAdapterHelper.setSlotAdapter(plain, AttachmentType.SCOPE, WIDE_SCOPE);
        no(SlotAdapterHelper.allowsAttachment(plain, AttachmentType.SCOPE, AWP_SCOPE),
                "a stored selection on a gun that does not offer it changes nothing");
    }


    // --- fixtures ---------------------------------------------------------------------------

    private static final class Fixture implements ICommonResourceProvider {
        private final Map<Identifier, VariantData> variantData = new HashMap<>();
        private final Map<Identifier, CommonAttachmentVariantIndex> variantIndex = new HashMap<>();
        private final Map<Identifier, SlotAdapterData> adapterData = new HashMap<>();
        private final Map<Identifier, CommonSlotAdapterIndex> adapterIndex = new HashMap<>();
        private final Map<Identifier, Set<String>> attachmentTags = new HashMap<>();
        private final Map<Identifier, Set<String>> allowTags = new HashMap<>();
        private final Map<Identifier, ItemStack> gunAttachments = new HashMap<>();

        Fixture() {
            attachmentTags.put(SCOPE_TAG, Set.of(AWP_SCOPE.toString(), SCOPE_ALT.toString()));
            // A deliberate cycle: the expander must terminate and still find both members.
            attachmentTags.put(ADAPTER_ROOT, ordered(LOW_SCOPE.toString(), MUZZLE_ADAPTER.toString(),
                    WIDE_SCOPE.toString(), "#" + ADAPTER_GROUP));
            attachmentTags.put(ADAPTER_GROUP, ordered("#" + ADAPTER_ROOT, id("fixture:not_an_adapter").toString()));
            allowTags.put(GUN, ordered("#fixture:adapter/slot", SCOPE.toString()));
            allowTags.put(GUN_NO_ADAPTERS, ordered(SCOPE.toString()));
        }

        @Override public GunData getGunData(Identifier id) { return null; }
        @Override public AttachmentData getAttachmentData(Identifier id) { return null; }
        @Override public BlockData getBlockData(Identifier id) { return null; }
        @Override public RecipeFilter getRecipeFilter(Identifier id) { return null; }
        @Override public CommonGunIndex getGunIndex(Identifier id) { return null; }
        @Override public CommonAmmoIndex getAmmoIndex(Identifier id) { return null; }
        @Override public CommonAttachmentIndex getAttachmentIndex(Identifier id) { return null; }
        @Override public CommonBlockIndex getBlockIndex(Identifier id) { return null; }
        @Override public LuaTable getScript(Identifier id) { return null; }
        @Override public Set<Map.Entry<Identifier, CommonGunIndex>> getAllGuns() { return Set.of(); }
        @Override public Set<Map.Entry<Identifier, CommonAmmoIndex>> getAllAmmos() { return Set.of(); }
        @Override public Set<Map.Entry<Identifier, CommonAttachmentIndex>> getAllAttachments() { return Set.of(); }
        @Override public Set<Map.Entry<Identifier, CommonBlockIndex>> getAllBlocks() { return Set.of(); }
        @Override public TableRecipe getTableRecipe(Identifier id) { return null; }
        @Override public Set<Map.Entry<Identifier, TableRecipe>> getAllTableRecipes() { return Set.of(); }

        @Override public Set<String> getAttachmentTags(Identifier id) {
            return attachmentTags.getOrDefault(id, Set.of());
        }

        @Override public Set<String> getAllowAttachmentTags(Identifier id) {
            return allowTags.getOrDefault(id, Set.of());
        }

        @Override public VariantData getAttachmentVariantData(Identifier id) {
            VariantData data = variantData.get(id);
            if (data == null && id.getPath().startsWith("variant_data/")) {
                data = new VariantData();
                variantData.put(id, data);
            }
            return data;
        }

        @Override public CommonAttachmentVariantIndex getAttachmentVariantIndex(Identifier id) {
            return variantIndex.get(id);
        }

        @Override public Set<Map.Entry<Identifier, CommonAttachmentVariantIndex>> getAllAttachmentVariants() {
            return Set.copyOf(variantIndex.entrySet());
        }

        @Override public SlotAdapterData getSlotAdapterData(Identifier id) {
            SlotAdapterData data = adapterData.get(id);
            if (data == null && id.getPath().startsWith("adapter_data/")) {
                data = new SlotAdapterData();
                adapterData.put(id, data);
            }
            return data;
        }

        @Override public CommonSlotAdapterIndex getSlotAdapterIndex(Identifier id) {
            return adapterIndex.get(id);
        }

        @Override public Set<Map.Entry<Identifier, CommonSlotAdapterIndex>> getAllSlotAdapters() {
            return Set.copyOf(adapterIndex.entrySet());
        }

        /** Registers the adapters referenced above; malformed ones point at existing data too. */
        void registerAdapters() {
            adapterIndex.put(LOW_SCOPE, CommonSlotAdapterIndex.getInstance(
                    adapterPojo("fixture:adapter_display/narrow", "fixture:adapter_data/narrow", AttachmentType.SCOPE,
                            List.of(SCOPE.toString()), 1), this));
            adapterIndex.put(WIDE_SCOPE, CommonSlotAdapterIndex.getInstance(
                    adapterPojo("fixture:adapter_display/wide", "fixture:adapter_data/wide", AttachmentType.SCOPE,
                            List.of(SCOPE_ALT.toString(), "#" + SCOPE_TAG), 5), this));
            adapterIndex.put(MUZZLE_ADAPTER, CommonSlotAdapterIndex.getInstance(
                    adapterPojo("fixture:adapter_display/muzzle", "fixture:adapter_data/muzzle", AttachmentType.MUZZLE,
                            List.of(SCOPE.toString()), 6), this));
            adapterIndex.put(UNOFFERED, CommonSlotAdapterIndex.getInstance(
                    adapterPojo("fixture:adapter_display/unoffered", "fixture:adapter_data/unoffered", AttachmentType.SCOPE,
                            List.of(SCOPE_ALT.toString()), 7), this));
        }

        ItemStack gunStack(Identifier gunId) {
            return ItemStack.of(new FakeGun(gunId));
        }

        ItemStack attachmentStack(Identifier attachmentId) {
            return ItemStack.of(new FakeAttachment(attachmentId));
        }
    }

    private static final class FakeGun extends Item implements IGun {
        private final Identifier gunId;

        private FakeGun(Identifier gunId) {
            this.gunId = gunId;
        }

        @Override public Identifier getGunId(ItemStack stack) { return gunId; }
        @Override public ItemStack getAttachment(ItemStack gun, AttachmentType type) { return ItemStack.EMPTY; }
        @Override public void installAttachment(ItemStack gun, ItemStack attachment) { }
        @Override public boolean allowAttachment(ItemStack gun, ItemStack attachment) { return true; }
        @Override public boolean allowAttachmentType(ItemStack gun, AttachmentType type) { return true; }
    }

    private static final class FakeAttachment extends Item implements IAttachment {
        private final Identifier attachmentId;

        private FakeAttachment(Identifier attachmentId) {
            this.attachmentId = attachmentId;
        }

        @Override public Identifier getAttachmentId(ItemStack stack) { return attachmentId; }
        @Override public AttachmentType getType(ItemStack stack) { return AttachmentType.SCOPE; }
        @Override public void setAttachmentId(ItemStack stack, Identifier id) { }
    }

    private static AttachmentVariantIndexPOJO variantPojo(String display, String data, List<Identifier> targets,
                                                          List<Identifier> tags) {
        return variantPojo(display, data, targets, tags, 0);
    }

    private static AttachmentVariantIndexPOJO variantPojo(String display, String data, List<Identifier> targets,
                                                          List<Identifier> tags, int sort) {
        AttachmentVariantIndexPOJO pojo = new AttachmentVariantIndexPOJO();
        set(pojo, "name", "fixture.variant");
        set(pojo, "display", display == null ? null : id(display));
        set(pojo, "data", data == null ? null : id(data));
        set(pojo, "targets", new ArrayList<>(targets));
        set(pojo, "targetTags", new ArrayList<>(tags));
        set(pojo, "sort", sort);
        return pojo;
    }

    private static SlotAdapterIndexPOJO adapterPojo(String display, String data, AttachmentType slot,
                                                    List<String> allowed, int sort) {
        SlotAdapterIndexPOJO pojo = new SlotAdapterIndexPOJO();
        set(pojo, "name", "fixture.adapter");
        set(pojo, "display", id(display));
        set(pojo, "data", id(data));
        set(pojo, "slot", slot);
        set(pojo, "allowedAttachments", new ArrayList<>(allowed));
        set(pojo, "sort", sort);
        return pojo;
    }

    /** The POJOs are Gson targets, so the fixture populates their private fields directly. */
    private static void set(Object target, String field, Object value) {
        try {
            var declared = target.getClass().getDeclaredField(field);
            declared.setAccessible(true);
            declared.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("fixture field " + field + " missing", e);
        }
    }

    private static Set<String> ordered(String... values) {
        return new LinkedHashSet<>(List.of(values));
    }

    private static Identifier id(String value) {
        return Identifier.parse(value);
    }

    private static void yes(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }

    private static void no(boolean condition, String message) {
        yes(!condition, message);
    }

    private static void same(Object expected, Object actual, String message) {
        checks++;
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError(message + " (expected " + expected + ", got " + actual + ")");
        }
    }

    private static void throwsIllegal(Runnable action, String message) {
        checks++;
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError(message);
    }
}
