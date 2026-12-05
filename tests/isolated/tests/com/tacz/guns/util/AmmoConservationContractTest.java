package com.tacz.guns.util;

import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.ammo.*;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

/** Real production unload/registry methods with a deterministic, transactional stub handler. */
class AmmoConservationContractTest {
    static final Identifier ID=Identifier.parse("test:ammo");
    static final Item GUN=new Item(1);
    static final Box BOX=new Box();
    static final Loose LOOSE=new Loose();
    static final AbstractGunItem IMPL=new AbstractGunItem();
    static final CommonGunIndex INDEX=new CommonGunIndex();
    static void check(boolean condition,String reason){if(!condition)throw new AssertionError(reason);}
    static ItemStack gun(int magazine, boolean barrel){var g=new ItemStack(GUN,1);g.magazine=magazine;g.barrel=barrel;return g;}
    static ItemStack ammo(int count){return AmmoItemBuilder.create().setId(ID).build().copyWithCount(count);}
    static ItemStack box(int count,int itemCount){var s=new ItemStack(BOX,itemCount);s.ammoId=ID;s.boxAmmo=count;return s;}
    static class Loose extends Item implements IAmmo {
        Loose(){super(64);} public Identifier getAmmoId(ItemStack s){return s.ammoId;}
        public void setAmmoId(ItemStack s,Identifier id){s.ammoId=id;}
        public boolean isAmmoOfGun(ItemStack gun,ItemStack s){return ID.equals(s.ammoId);}
    }
    static ItemStack loose(int count){var s=new ItemStack(LOOSE,count);s.ammoId=ID;return s;}
    static class Box extends Item implements IAmmoBox {
        Box(){super(1);} public Identifier getAmmoId(ItemStack b){return b.ammoId;} public int getAmmoCount(ItemStack b){return b.creative||b.all?Integer.MAX_VALUE:b.boxAmmo;}
        public void setAmmoId(ItemStack b,Identifier id){b.ammoId=id;} public void setAmmoCount(ItemStack b,int n){b.boxAmmo=b.creative?Integer.MAX_VALUE:n;}
        public boolean isAmmoBoxOfGun(ItemStack g,ItemStack b){return b.all||ID.equals(b.ammoId);}
        public ItemStack setAmmoLevel(ItemStack b,int n){b.boxLevel=n;return b;} public int getAmmoLevel(ItemStack b){return b.boxLevel;}
        public boolean isCreative(ItemStack b){return b.creative;} public boolean isAllTypeCreative(ItemStack b){return b.all;}
        public ItemStack setCreative(ItemStack b,boolean all){b.creative=!all;b.all=all;return b;}
    }
    /** Each slot participates in the upstream SnapshotJournal implementation separately. */
    static class Slots implements ResourceHandler<ItemResource> {
        ItemStack[] slots;
        boolean rejectBox;
        Runnable onCommit = () -> {};
        final SlotJournal[] journals;
        Slots(int size) {
            slots = new ItemStack[size];
            Arrays.fill(slots, ItemStack.EMPTY);
            journals = new SlotJournal[size];
            for (int i = 0; i < size; i++) journals[i] = new SlotJournal(i);
        }
        final class SlotJournal extends net.neoforged.neoforge.transfer.transaction.SnapshotJournal<ItemStack> {
            final int index;
            SlotJournal(int index) { this.index = index; }
            @Override protected ItemStack createSnapshot() { return slots[index].copy(); }
            @Override protected void revertToSnapshot(ItemStack before) { slots[index] = before; }
            @Override protected void onRootCommit(ItemStack before) { onCommit.run(); }
        }
        void set(int i, ItemStack stack) { slots[i] = stack.copy(); }
        public int size() { return slots.length; }
        public ItemResource getResource(int i) { return ItemResource.of(slots[i]); }
        public long getAmountAsLong(int i) { return slots[i].getCount(); }
        public long getCapacityAsLong(int i, ItemResource resource) { return 64; }
        public boolean isValid(int i, ItemResource resource) { return true; }
        public int extract(int i, ItemResource resource, int amount, TransactionContext tx) {
            var old = slots[i];
            if (old.isEmpty() || !getResource(i).equals(resource)) return 0;
            int taken = Math.min(old.getCount(), amount);
            if (taken > 0) {
                journals[i].updateSnapshots(tx);
                slots[i] = old.copyWithCount(old.getCount() - taken);
            }
            return taken;
        }
        public int insert(int i, ItemResource resource, int amount, TransactionContext tx) {
            if (amount <= 0 || resource.isEmpty()) return 0;
            var incoming = resource.toStack(1);
            if (rejectBox && incoming.getItem() instanceof Box) return 0;
            var old = slots[i];
            if (!old.isEmpty() && !getResource(i).equals(resource)) return 0;
            int inserted = Math.min(incoming.getMaxStackSize() - old.getCount(), amount);
            if (inserted > 0) {
                journals[i].updateSnapshots(tx);
                slots[i] = resource.toStack(old.getCount() + inserted);
            }
            return inserted;
        }
    }
    @Test @DisplayName("box refund and chamber conservation")
    void box_refund_and_chamber_conservation() {
        var inv=new Slots(1);inv.set(0,box(5,1));var level=new ServerLevel();var player=new Player(level,inv);var g=gun(8,true);
        int n=GunAmmoUnloadHelper.unloadAmmo(player,g,IMPL,INDEX,true,-1);
        check(n==9&&g.magazine==0&&!g.barrel,"wrong magazine/chamber settlement");
        check(ItemUtil.getStack(inv,0).boxAmmo==14&&level.drops.isEmpty(),"box copy was not written back");
    }
    @Test @DisplayName("failed box reinsertion rolls back before loose fallback")
    void failed_box_reinsertion_rolls_back_before_loose_fallback() {
        var inv=new Slots(2);inv.set(0,box(5,1));inv.rejectBox=true;var level=new ServerLevel();var player=new Player(level,inv);var g=gun(5,false);
        int n=GunAmmoUnloadHelper.unloadAmmo(player,g,IMPL,INDEX,false,-1);
        check(n==5&&g.magazine==0,"loose fallback not settled");
        check(ItemUtil.getStack(inv,0).boxAmmo==5,"failed replacement did not roll back");
        check(ItemUtil.getStack(inv,1).getCount()==5,"refund not put in free slot");
    }
    @Test @DisplayName("loose ammo stacks before empty slots")
    void loose_ammo_stacks_before_empty_slots() {
        var inv=new Slots(2);inv.set(1,ammo(60));var n=GunAmmoUnloadHelper.insertStacking(inv,ammo(10));
        check(n==10&&ItemUtil.getStack(inv,1).getCount()==64&&ItemUtil.getStack(inv,0).getCount()==6,"empty slot used before existing stack");
    }
    @Test @DisplayName("failed spawn preserves unaccepted rounds")
    void failed_spawn_preserves_unaccepted_rounds() {
        var inv=new Slots(1);inv.set(0,ammo(62));var level=new ServerLevel();level.accept=false;var player=new Player(level,inv);var g=gun(5,false);
        int n=GunAmmoUnloadHelper.unloadAmmo(player,g,IMPL,INDEX,false,-1);
        check(n==2&&g.magazine==3&&ItemUtil.getStack(inv,0).getCount()==64&&level.drops.isEmpty(),"rejected overflow debited from gun");
    }
    @Test @DisplayName("successful player overflow drops exactly the settled rounds")
    void successful_player_overflow_drops_exactly_the_settled_rounds() {
        var inv=new Slots(0);var level=new ServerLevel();var player=new Player(level,inv);var g=gun(3,true);
        int n=GunAmmoUnloadHelper.unloadAmmo(player,g,IMPL,INDEX,true,-1);
        check(n==4&&g.magazine==0&&!g.barrel&&level.drops.size()==1,"drop did not settle all rounds");
        check(level.drops.getFirst().stack.getCount()==4&&level.drops.getFirst().delay==40,"incorrect physical drop");
    }
    @Test @DisplayName("non-player entity capability")
    void non_player_entity_capability() {
        var inv=new Slots(1);inv.set(0,box(10,1));var level=new ServerLevel();var npc=new LivingEntity(level);npc.capability=inv;var g=gun(7,false);
        int n=GunAmmoUnloadHelper.unloadAmmo(npc,g,IMPL,INDEX,false,-1);
        check(n==7&&ItemUtil.getStack(inv,0).boxAmmo==17&&g.magazine==0,"non-player capability ignored");
    }
    @Test @DisplayName("malformed multi-box slots are not rewritten")
    void malformed_multi_box_slots_are_not_rewritten() {
        var inv=new Slots(1);inv.set(0,box(8,2));var level=new ServerLevel();level.accept=false;var p=new Player(level,inv);var g=gun(6,false);
        int n=GunAmmoUnloadHelper.unloadAmmo(p,g,IMPL,INDEX,false,-1);
        check(n==0&&g.magazine==6&&ItemUtil.getStack(inv,0).boxAmmo==8,"malformed boxes overwritten");
        check(AmmoSourceRegistry.consumeAmmo(inv,g,3)==0&&ItemUtil.getStack(inv,0).boxAmmo==8,"consume rewrote malformed stack");
    }
    @Test @DisplayName("custom source partial acceptance has no item fallback")
    void custom_source_partial_acceptance_has_no_item_fallback() {
        var inv=new Slots(1);var level=new ServerLevel();var p=new Player(level,inv);var g=gun(5,true);
        AmmoSource source=new AmmoSource(){public boolean hasAmmo(LivingEntity s,ItemStack g){return true;}public int consumeAmmo(LivingEntity s,ItemStack g,int n){return n;}
            public int returnAmmo(LivingEntity s,ItemStack g,int offered){return 2;}};
        AmmoSourceProvider provider=(s,stack)->source;AmmoSourceRegistry.register(provider);
        try {int n=GunAmmoUnloadHelper.unloadAmmo(p,g,IMPL,INDEX,true,-1);
            check(n==2&&g.magazine==3&&g.barrel&&inv.getAmountAsLong(0)==0&&level.drops.isEmpty(),"custom source partial refund lost or materialized ammo");}
        finally {AmmoSourceRegistry.unregister(provider);}
    }
    @Test @DisplayName("dummy reserve capacity and chamber conservation")
    void dummy_reserve_capacity_and_chamber_conservation() {
        var inv=new Slots(0);var level=new ServerLevel();var p=new Player(level,inv);var g=gun(5,true);g.useDummy=true;g.hasMaxDummy=true;g.maxDummy=10;g.dummy=8;
        int n=GunAmmoUnloadHelper.unloadAmmo(p,g,IMPL,INDEX,true,-1);
        check(n==2&&g.magazine==3&&g.barrel&&g.dummy==10,"dummy reserve capacity not respected");
    }
    @Test @DisplayName("box consumption commits or rolls back atomically")
    void box_consumption_commits_or_rolls_back_atomically() {
        var inv=new Slots(1);inv.set(0,box(9,1));var g=gun(0,false);
        int n=AmmoSourceRegistry.consumeAmmo(inv,g,4);
        check(n==4&&ItemUtil.getStack(inv,0).boxAmmo==5,"consumption not written back");
        inv.rejectBox=true;n=AmmoSourceRegistry.consumeAmmo(inv,g,2);
        check(n==0&&ItemUtil.getStack(inv,0).boxAmmo==5,"failed consumption was not rolled back");
    }
    @Test @DisplayName("magazine detach returns all 129 rounds in 3 stacks and preserves chamber")
    void magazine_detach_returns_all_129_rounds_in_3_stacks_and_preserves_chamber() {
        var inv=new Slots(3);var level=new ServerLevel();var player=new Player(level,inv);var g=gun(129,true);
        GunAmmoUnloadHelper.unloadMagazineForAttachmentChange(player,g,IMPL,INDEX);
        check(g.magazine==0&&g.barrel&&inv.slots[0].getCount()==64&&inv.slots[1].getCount()==64&&inv.slots[2].getCount()==1,"multi-stack detach lost ammo or changed chamber");
    }
    @Test @DisplayName("detach bypasses boxes/custom sources and conserves a rejected drop")
    void detach_bypasses_boxes_custom_sources_and_conserves_a_rejected_drop() {
        var inv=new Slots(2);inv.set(0,box(10,1));inv.set(1,ammo(62));var level=new ServerLevel();level.accept=false;var player=new Player(level,inv);var g=gun(5,true);
        var calls=new int[]{0};AmmoSource source=new AmmoSource(){public boolean hasAmmo(LivingEntity s,ItemStack g){return true;}public int consumeAmmo(LivingEntity s,ItemStack g,int n){return n;}
            public int returnAmmo(LivingEntity s,ItemStack g,int n){calls[0]++;return 0;}};
        AmmoSourceProvider provider=(shooter,stack)->source;AmmoSourceRegistry.register(provider);
        try {GunAmmoUnloadHelper.unloadMagazineForAttachmentChange(player,g,IMPL,INDEX);
            check(g.magazine==3&&g.barrel&&inv.slots[0].boxAmmo==10&&inv.slots[1].getCount()==64&&calls[0]==0,"detach should refund loose ammo only and retain rejected rounds");}
        finally {AmmoSourceRegistry.unregister(provider);}
    }
    @Test @DisplayName("detach preserves rounds beyond dummy reserve capacity")
    void detach_preserves_rounds_beyond_dummy_reserve_capacity() {
        var inv=new Slots(0);var level=new ServerLevel();var player=new Player(level,inv);var g=gun(5,true);g.useDummy=true;g.hasMaxDummy=true;g.maxDummy=10;g.dummy=8;
        GunAmmoUnloadHelper.unloadMagazineForAttachmentChange(player,g,IMPL,INDEX);
        check(g.magazine==3&&g.dummy==10&&g.barrel&&level.drops.isEmpty(),"detach lost ammo to dummy reserve limit");
    }
    @Test @DisplayName("creative detach refills to new magazine capacity")
    void creative_detach_refills_to_new_magazine_capacity() {
        var inv=new Slots(0);var level=new ServerLevel();var player=new Player(level,inv);player.creative=true;var g=gun(5,true);
        GunAmmoUnloadHelper.unloadMagazineForAttachmentChange(player,g,IMPL,INDEX);
        check(g.magazine==30&&g.barrel&&level.drops.isEmpty(),"creative behavior changed");
    }
    @Test @DisplayName("fuel detach discards magazine only")
    void fuel_detach_discards_magazine_only() {
        var level=new ServerLevel();var player=new Player(level,new Slots(0));var g=gun(5,true);INDEX.data.reload.type=com.tacz.guns.resource.pojo.data.gun.FeedType.FUEL;
        try {GunAmmoUnloadHelper.unloadMagazineForAttachmentChange(player,g,IMPL,INDEX);check(g.magazine==0&&g.barrel&&level.drops.isEmpty(),"fuel behavior changed");
            var dummy=gun(5,true);dummy.useDummy=true;GunAmmoUnloadHelper.unloadMagazineForAttachmentChange(player,dummy,IMPL,INDEX);check(dummy.magazine==0&&dummy.dummy==0&&dummy.barrel,"dummy fuel behavior changed");}
        finally {INDEX.data.reload.type=com.tacz.guns.resource.pojo.data.gun.FeedType.MAGAZINE;}
    }
    @Test @DisplayName("detach caps work and retains excess loaded rounds")
    void detach_caps_work_and_retains_excess_loaded_rounds() {
        var level=new ServerLevel();var player=new Player(level,new Slots(0));var g=gun(64*256+1,true);
        GunAmmoUnloadHelper.unloadMagazineForAttachmentChange(player,g,IMPL,INDEX);
        check(g.magazine==1&&g.barrel&&level.drops.size()==256,"large count was not bounded/conserved");
    }
    @Test @DisplayName("accepted entity transfers the original offered count")
    void accepted_entity_transfers_the_original_offered_count() {
        var level=new ServerLevel();level.mutateOnAccept=true;var player=new Player(level,new Slots(0));var g=gun(3,true);
        GunAmmoUnloadHelper.unloadMagazineForAttachmentChange(player,g,IMPL,INDEX);
        check(g.magazine==0&&g.barrel,"accepted entity modification caused duplicate ammunition");
    }
    @Test @DisplayName("inventory-ammo detach is a no-op")
    void inventory_ammo_detach_is_a_no_op() {
        var level=new ServerLevel();var player=new Player(level,new Slots(0));var g=gun(5,true);g.useInventory=true;
        GunAmmoUnloadHelper.unloadMagazineForAttachmentChange(player,g,IMPL,INDEX);
        check(g.magazine==5&&g.barrel&&level.drops.isEmpty(),"inventory-ammo detach should not settle");
    }
    @Test @DisplayName("box rollback is local and consumption continues through later slots")
    void box_rollback_is_local_and_consumption_continues_through_later_slots() {
        var inv=new Slots(3); inv.set(0,loose(2)); inv.set(1,box(5,1)); inv.set(2,loose(3)); inv.rejectBox=true;
        var g=gun(0,false); int n=AmmoSourceRegistry.consumeAmmo(inv,g,5);
        check(n==5 && inv.slots[0].isEmpty() && inv.slots[1].boxAmmo==5 && inv.slots[2].isEmpty(),
                "rejected box stopped later loose ammo or undid earlier extraction");
    }
    @Test @DisplayName("single-type and all-type infinite boxes supply rounds without a write")
    void single_type_and_all_type_infinite_boxes_supply_rounds_without_a_write() {
        for(boolean all:new boolean[]{false,true}) {
            var inv=new Slots(1); var b=box(1,1); b.creative=!all; b.all=all; inv.set(0,b); inv.rejectBox=true;
            int n=AmmoSourceRegistry.consumeAmmo(inv,gun(0,false),12);
            check(n==12 && inv.slots[0].getCount()==1 && inv.slots[0].boxAmmo==1,
                    "an infinite box required a writable equipment slot");
        }
    }
    @Test @DisplayName("250 seeded quick-unload scenarios conserve physical ammunition")
    void seededQuickUnloadConservesPhysicalAmmunition() {
        var random = new Random(120263);
        for (int trial = 0; trial < 250; trial++) {
            var inv = new Slots(3);
            int boxRounds = random.nextInt(51);
            inv.set(0, box(boxRounds, 1));
            int loose = random.nextInt(65);
            if (loose > 0) inv.set(1, ammo(loose));
            if (random.nextBoolean()) inv.set(2, new ItemStack(new Item(64), 64));
            var level = new ServerLevel();
            level.accept = random.nextBoolean();
            var player = new Player(level, inv);
            var gun = gun(random.nextInt(201), random.nextBoolean());
            int before = gun.magazine + (gun.barrel ? 1 : 0) + boxRounds + loose;
            int loadedBefore = gun.magazine + (gun.barrel ? 1 : 0);
            int settled = GunAmmoUnloadHelper.unloadAmmo(player, gun, IMPL, INDEX, true, -1);
            int loadedAfter = gun.magazine + (gun.barrel ? 1 : 0);
            int physical = 0;
            for (var stack : inv.slots) {
                if (stack.getItem() instanceof Box) physical += stack.boxAmmo;
                else if (stack.getItem() == AmmoItemBuilder.AMMO) physical += stack.getCount();
            }
            for (var drop : level.drops) physical += drop.stack.getCount();
            check(before == loadedAfter + physical, "round conservation failed in trial " + trial);
            check(settled == loadedBefore - loadedAfter, "settlement mismatch in trial " + trial);
        }
    }

}
