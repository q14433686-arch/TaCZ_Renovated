package com.tacz.guns.client.gui.components.refit;

import com.tacz.guns.client.gui.GunRefitScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

public class InventoryAttachmentSlot extends Button implements IStackTooltip {
    private final int slotIndex;
    private final Inventory inventory;
    private final ItemStack virtualItem;

    public InventoryAttachmentSlot(int pX, int pY, int slotIndex, Inventory inventory, Button.OnPress onPress) {
        super(pX, pY, 18, 18, Component.empty(), onPress, DEFAULT_NARRATION);
        this.slotIndex = slotIndex;
        this.inventory = inventory;
        this.virtualItem = null;
    }

    /** This preview is not an inventory stack and is never sent to the server. */
    public InventoryAttachmentSlot(int pX, int pY, ItemStack virtualItem, Button.OnPress onPress) {
        super(pX, pY, 18, 18, Component.empty(), onPress, DEFAULT_NARRATION);
        this.slotIndex = -1;
        this.inventory = null;
        this.virtualItem = virtualItem.copy();
    }

    public boolean isVirtual() { return virtualItem != null; }

    private ItemStack displayedItem() {
        if (virtualItem != null) return virtualItem;
        return 0 <= slotIndex && slotIndex < inventory.getContainerSize() ? inventory.getItem(slotIndex) : ItemStack.EMPTY;
    }

    @Override
    public void renderTooltip(Consumer<ItemStack> consumer) {
        if (this.isHoveredOrFocused()) consumer.accept(displayedItem());
    }

    @Override
    protected void renderContents(GuiGraphics graphics, int pMouseX, int pMouseY, float pPartialTick) {
        int x = getX(), y = getY();
        if (isHoveredOrFocused()) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, GunRefitScreen.SLOT_TEXTURE, x, y, 0, 0, width, height, 18, 18);
        } else {
            graphics.blit(RenderPipelines.GUI_TEXTURED, GunRefitScreen.SLOT_TEXTURE, x + 1, y + 1, 1, 1, width - 2, height - 2, 18, 18);
        }
        graphics.renderItem(displayedItem(), x + 1, y + 1);
        // A gold corner and tooltip distinguish a free preview from an owned inventory item.
        if (isVirtual()) graphics.fill(x + 1, y + 1, x + 4, y + 4, 0xFFFFC044);
    }

    public int getSlotIndex() {
        return slotIndex;
    }
}
