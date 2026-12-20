package com.tacz.guns.client.gui;

import com.tacz.guns.mixin.client.ScreenAccessor;
import com.tacz.guns.GunMod;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.client.animation.screen.RefitTransform;
import com.tacz.guns.client.gui.components.FlatColorButton;
import com.tacz.guns.client.gui.components.refit.*;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.client.resource.index.ClientAttachmentIndex;
import com.tacz.guns.client.sound.SoundPlayManager;
import com.tacz.guns.network.message.ClientMessageLaserColor;
import com.tacz.guns.network.message.ClientMessageInstallVirtualAttachment;
import com.tacz.guns.network.message.ClientMessageRefitGun;
import com.tacz.guns.network.message.ClientMessageSelectRefitOption;
import com.tacz.guns.network.message.ClientMessageUnloadAttachment;
import com.tacz.guns.sound.SoundManager;
import com.tacz.guns.resource.index.CommonAttachmentVariantIndex;
import com.tacz.guns.resource.index.CommonSlotAdapterIndex;
import com.tacz.guns.util.SlotAdapterHelper;
import com.tacz.guns.util.VariantHelper;
import com.tacz.guns.util.VirtualOemAttachment;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class GunRefitScreen extends Screen {
    public static final Identifier SLOT_TEXTURE = Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "textures/gui/refit_slot.png");
    public static final Identifier TURN_PAGE_TEXTURE = Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "textures/gui/refit_turn_page.png");
    public static final Identifier UNLOAD_TEXTURE = Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "textures/gui/refit_unload.png");
    public static final Identifier ICONS_TEXTURE = Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "textures/gui/refit_slot_icons.png");

    public static final int ICON_UV_SIZE = 32;
    public static final int SLOT_SIZE = 18;
    private static final int INVENTORY_ATTACHMENT_SLOT_COUNT = 8;
    private static final int REFIT_OPTION_BUTTON_WIDTH = 78;
    private static final int REFIT_OPTION_BUTTON_HEIGHT = 12;
    private static final int REFIT_OPTION_BUTTON_SPACING = 1;
    private static boolean HIDE_GUN_PROPERTY_DIAGRAMS = true;

    private int currentPage = 0;

    public GunRefitScreen() {
        super(Component.literal("Gun Refit Screen"));
        RefitTransform.init();
    }

    public static int getSlotTextureXOffset(ItemStack gunItem, AttachmentType attachmentType) {
        IGun iGun = IGun.getIGunOrNull(gunItem);
        if (iGun == null) {
            return -1;
        }
        if (!iGun.allowAttachmentType(gunItem, attachmentType)) {
            return ICON_UV_SIZE * 6;
        }
        switch (attachmentType) {
            case GRIP -> {
                return 0;
            }
            case LASER -> {
                return ICON_UV_SIZE;
            }
            case MUZZLE -> {
                return ICON_UV_SIZE * 2;
            }
            case SCOPE -> {
                return ICON_UV_SIZE * 3;
            }
            case STOCK -> {
                return ICON_UV_SIZE * 4;
            }
            case EXTENDED_MAG -> {
                return ICON_UV_SIZE * 5;
            }
        }
        return -1;
    }

    public static int getSlotsTextureWidth() {
        return ICON_UV_SIZE * 7;
    }

    @Override
    public void init() {
        this.clearWidgets();
        // 添加配件槽位
        this.addAttachmentTypeButtons();
        // 添加可选配件列表
        this.addInventoryAttachmentButtons();
        // 添加属性图隐藏按钮
        if (HIDE_GUN_PROPERTY_DIAGRAMS) {
            this.addRenderableWidget(new FlatColorButton(11, 11, 288, 16,
                    Component.translatable("gui.tacz.gun_refit.property_diagrams.show"), b -> switchHideButton()));
        } else {
            this.addRenderableWidget(new FlatColorButton(14, 14, 12, 12, Component.literal("S"), b -> {
                LocalPlayer player = Minecraft.getInstance().player;
                if (player == null || player.isSpectator()) return;
                if (IGun.mainHandHoldGun(player)) {
                    IClientPlayerGunOperator.fromLocalPlayer(player).fireSelect();
                    this.init();
                }
            }).setTooltips(Component.translatable("gui.tacz.gun_refit.property_diagrams.fire_mode.switch")));
            int buttonYOffset = GunPropertyDiagrams.getHidePropertyButtonYOffset();
            this.addRenderableWidget(new FlatColorButton(11, buttonYOffset, 288, 12,
                    Component.translatable("gui.tacz.gun_refit.property_diagrams.hide"), b -> switchHideButton()));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float pPartialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, pPartialTick);

        if (!HIDE_GUN_PROPERTY_DIAGRAMS) {
            GunPropertyDiagrams.draw(graphics, font, 11, 11);
        }

        // 26.2 tooltip API: widgets push tooltip contents through their existing consumer hooks.
        ((ScreenAccessor) this).tacz$getRenderables().stream().filter(w -> w instanceof IComponentTooltip).forEach(w -> {
            IComponentTooltip tooltipWidget = (IComponentTooltip) w;
            tooltipWidget.renderTooltip(lines -> graphics.setTooltipForNextFrame(font, lines, java.util.Optional.empty(), mouseX, mouseY));
        });
        ((ScreenAccessor) this).tacz$getRenderables().stream().filter(w -> w instanceof IStackTooltip).forEach(w -> {
            IStackTooltip tooltipWidget = (IStackTooltip) w;
            tooltipWidget.renderTooltip(stack -> {
                if (!stack.isEmpty()) {
                    List<Component> lines = Screen.getTooltipFromItem(Minecraft.getInstance(), stack);
                    lines = new ArrayList<>(lines);
                    if (isBuiltinOem(stack) && !lines.isEmpty()) {
                        lines.set(0, lines.getFirst().copy().append(Component.translatable("gui.tacz.refit.builtin_suffix")));
                    }
                    if (tooltipWidget instanceof InventoryAttachmentSlot slot && slot.isVirtual()) {
                        lines.add(Component.translatable("gui.tacz.gun_refit.virtual_oem").withStyle(ChatFormatting.GOLD));
                    }
                    graphics.setTooltipForNextFrame(font, lines, stack.getTooltipImage(), mouseX, mouseY);
                }
            });
        });
    }

    private static boolean isBuiltinOem(ItemStack stack) {
        return stack.getItem() instanceof com.tacz.guns.api.item.IAttachment part
                && com.tacz.guns.util.VirtualOemAttachment.isBuiltinAttachment(part.getAttachmentId(stack));
    }

    /**
     * 改装界面<b>不要</b>全屏模糊 —— 与上游 1.21.1 行为一致。
     *
     * <p>上游 {@code GunRefitScreen} 里有一个空实现的
     * <pre>
     * &#64;Override protected void renderBlurredBackground(float partialTick) { }
     * </pre>
     * 移植时漏掉了，于是走 vanilla 默认实现，改装界面糊上一层背景模糊。
     *
     * <p>26.2 的对应方法改名为 {@code extractBlurredBackground(GuiGraphicsExtractor)}，
     * 调用链（字节码确认）：
     * <pre>
     * Screen#extractBackground
     *   -> Screen#extractBlurredBackground
     *        -> if (options.getMenuBackgroundBlurriness() != 0)
     *               graphics.blurBeforeThisStratum();
     * </pre>
     * 覆写为空即可精确复刻上游「不模糊」的效果。
     *
     * <p>这里必须留空而不是不覆写：玩家一边看着枪模型一边装配件，
     * 背景模糊会把枪身也一起糊掉（模糊是整个 stratum 之前的全屏后处理），
     * 严重影响观察配件外观 —— 这正是上游特意关掉它的原因。
     */
    @Override
    protected void extractBlurredBackground(GuiGraphicsExtractor graphics) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Variants and slot adapters need the negotiated option channel; old servers never see it. */
    private boolean canSelectRefitOption() {
        Object connection = this.minecraft.getConnection();
        return connection instanceof ICommonPacketListener listener
                && listener.hasChannel(ClientMessageSelectRefitOption.TYPE);
    }

    private boolean canRequestVirtual() {
        Object connection = this.minecraft.getConnection();
        return connection instanceof ICommonPacketListener listener
                && listener.hasChannel(ClientMessageInstallVirtualAttachment.TYPE);
    }

    private void addInventoryAttachmentButtons() {
        LocalPlayer player = this.minecraft.player;
        AttachmentType type = RefitTransform.getCurrentTransformType();
        if (type == AttachmentType.NONE || player == null) return;
        Inventory inventory = player.getInventory();
        ItemStack gunItem = player.getMainHandItem();
        IGun gun = IGun.getIGunOrNull(gunItem);
        if (gun == null) return;
        int gunSlot = inventory.getSelectedSlot();
        Identifier gunId = gun.getGunId(gunItem);
        var options = RefitAttachmentOptions.collect(inventory, gunItem, type, canRequestVirtual());
        var page = RefitAttachmentOptions.page(options, currentPage, INVENTORY_ATTACHMENT_SLOT_COUNT);
        currentPage = page.index();
        int startX = this.width - 30;
        int startY = 50;
        for (int i = 0; i < page.entries().size(); i++) {
            var entry = page.entries().get(i);
            int y = startY + i * SLOT_SIZE;
            if (entry.isVirtual()) {
                this.addRenderableWidget(new InventoryAttachmentSlot(startX, y, entry.stack(), b ->
                        requestVirtual(player, gunSlot, gunId, type, entry.virtualId(), entry.stack())));
            } else {
                this.addRenderableWidget(new InventoryAttachmentSlot(startX, y, entry.slot(), inventory, b -> {
                    int slotIndex = ((InventoryAttachmentSlot) b).getSlotIndex();
                    SoundPlayManager.playerRefitSound(inventory.getItem(slotIndex), player, SoundManager.INSTALL_SOUND);
                    ClientMessageRefitGun message = new ClientMessageRefitGun(slotIndex, inventory.getSelectedSlot(), type);
                    ClientPacketDistributor.sendToServer(message);
                }));
            }
        }
        RefitTurnPageButton turnPageButtonUp = new RefitTurnPageButton(startX, startY - 10, true, b -> {
            if (currentPage > 0) {
                currentPage--;
                init();
            }
        });
        RefitTurnPageButton turnPageButtonDown = new RefitTurnPageButton(startX, startY + SLOT_SIZE * INVENTORY_ATTACHMENT_SLOT_COUNT + 2, false, b -> {
            if (currentPage < page.last()) {
                currentPage++;
                init();
            }
        });
        if (currentPage < page.last()) this.addRenderableWidget(turnPageButtonDown);
        if (currentPage > 0) this.addRenderableWidget(turnPageButtonUp);
    }

    private void requestVirtual(LocalPlayer player, int slot, Identifier gunId, AttachmentType type,
                                Identifier id, ItemStack preview) {
        Inventory inventory = player.getInventory();
        if (this.minecraft.player != player || !player.isAlive() || player.isSpectator() || !canRequestVirtual()
                || RefitTransform.getCurrentTransformType() != type || id == null
                || !RefitAttachmentOptions.canSend(inventory, slot, gunId, type)) {
            // A full inventory only blocks replacing a physical part; explain that case only.
            if (id != null && RefitAttachmentOptions.blockedByFullInventory(inventory, slot, type)) {
                player.sendSystemMessage(Component.translatable("gui.tacz.gun_refit.unload.no_space"));
            }
            return;
        }
        // The server may only trust its own selection; sending the held-slot packet first
        // avoids a desynchronised request after a quick slot switch.
        if (this.minecraft.gameMode != null) this.minecraft.gameMode.ensureHasSentCarriedItem();
        SoundPlayManager.playerRefitSound(preview, player, SoundManager.INSTALL_SOUND);
        ClientPacketDistributor.sendToServer(new ClientMessageInstallVirtualAttachment(slot, gunId, type, id));
    }

    /**
     * Variant chooser for the mounted attachment.
     *
     * <p>Only variants whose index still applies to this attachment are listed, and the
     * "standard" entry clears the selection. The current choice is marked with a prefix rather
     * than a separate widget, so the list stays a single column.</p>
     */
    private void addVariantButtons(AttachmentType type, ItemStack attachmentItem, Inventory inventory, int x, int y) {
        IAttachment attachment = IAttachment.getIAttachmentOrNull(attachmentItem);
        if (attachment == null) {
            return;
        }
        Identifier attachmentId = attachment.getAttachmentId(attachmentItem);
        if (attachmentId == null) {
            return;
        }
        List<Map.Entry<Identifier, CommonAttachmentVariantIndex>> variants =
                TimelessAPI.getAllCommonAttachmentVariantIndex().stream()
                        .filter(entry -> entry.getValue().appliesTo(attachmentId))
                        .sorted(Comparator.comparingInt(entry -> entry.getValue().getSort()))
                        .toList();
        if (variants.isEmpty()) {
            return;
        }
        Identifier current = VariantHelper.getVariant(attachmentItem);
        Component standardLabel = current == null
                ? Component.literal("> ").append(Component.translatable("gui.tacz.refit.variant_default"))
                : Component.translatable("gui.tacz.refit.variant_default");
        this.addRenderableWidget(new FlatColorButton(x, y, REFIT_OPTION_BUTTON_WIDTH, REFIT_OPTION_BUTTON_HEIGHT,
                standardLabel, b -> sendRefitOption(inventory, type, ClientMessageSelectRefitOption.Kind.VARIANT, null)));
        int currentY = y + REFIT_OPTION_BUTTON_HEIGHT + REFIT_OPTION_BUTTON_SPACING;
        for (Map.Entry<Identifier, CommonAttachmentVariantIndex> entry : variants) {
            Identifier variantId = entry.getKey();
            Component name = Component.translatable(Objects.requireNonNullElse(
                    entry.getValue().getPojo().getName(), variantId.toString()));
            Component label = variantId.equals(current) ? Component.literal("> ").append(name) : name;
            this.addRenderableWidget(new FlatColorButton(x, currentY, REFIT_OPTION_BUTTON_WIDTH,
                    REFIT_OPTION_BUTTON_HEIGHT, label,
                    b -> sendRefitOption(inventory, type, ClientMessageSelectRefitOption.Kind.VARIANT, variantId)));
            currentY += REFIT_OPTION_BUTTON_HEIGHT + REFIT_OPTION_BUTTON_SPACING;
        }
    }

    /**
     * Slot-adapter chooser. An adapter that does not admit the currently mounted part, and the
     * "no adapter" entry while that part is only allowed by an adapter, are shown disabled with
     * an explanation instead of being hidden: the player needs to know to unload first.
     */
    private void addSlotAdapterButtons(AttachmentType type, ItemStack attachmentItem, Inventory inventory, int x, int y) {
        ItemStack gunItem = inventory.getItem(inventory.getSelectedSlot());
        List<Map.Entry<Identifier, CommonSlotAdapterIndex>> adapters =
                SlotAdapterHelper.getAvailableSlotAdapters(gunItem, type);
        if (adapters.isEmpty()) {
            return;
        }
        Identifier attachmentId = null;
        if (!attachmentItem.isEmpty()) {
            IAttachment attachment = IAttachment.getIAttachmentOrNull(attachmentItem);
            if (attachment == null || attachment.getType(attachmentItem) != type) {
                return;
            }
            attachmentId = attachment.getAttachmentId(attachmentItem);
        }

        Identifier current = SlotAdapterHelper.getSelectedAvailableSlotAdapter(gunItem, type);
        int currentY = y;
        boolean noneSelected = current == null;
        Component noneLabel = noneSelected
                ? Component.literal("> ").append(Component.translatable("gui.tacz.refit.adapter_none"))
                : Component.translatable("gui.tacz.refit.adapter_none");
        FlatColorButton noneButton = new FlatColorButton(x, currentY, REFIT_OPTION_BUTTON_WIDTH,
                REFIT_OPTION_BUTTON_HEIGHT, noneLabel,
                b -> sendRefitOption(inventory, type, ClientMessageSelectRefitOption.Kind.ADAPTER, null));
        if (attachmentId != null && !SlotAdapterHelper.allowsDirectAttachment(gunItem, attachmentId)) {
            // Clearing now would leave a mounted part the gun no longer permits.
            noneButton.active = false;
            noneButton.setTooltips("gui.tacz.refit.adapter_requires_unload");
        }
        this.addRenderableWidget(noneButton);
        currentY += REFIT_OPTION_BUTTON_HEIGHT + REFIT_OPTION_BUTTON_SPACING;

        for (Map.Entry<Identifier, CommonSlotAdapterIndex> entry : adapters) {
            Identifier adapterId = entry.getKey();
            Component name = Component.translatable(Objects.requireNonNullElse(
                    entry.getValue().getPojo().getName(), adapterId.toString()));
            Component label = adapterId.equals(current) ? Component.literal("> ").append(name) : name;
            FlatColorButton adapterButton = new FlatColorButton(x, currentY, REFIT_OPTION_BUTTON_WIDTH,
                    REFIT_OPTION_BUTTON_HEIGHT, label,
                    b -> sendRefitOption(inventory, type, ClientMessageSelectRefitOption.Kind.ADAPTER, adapterId));
            if (attachmentId != null && !entry.getValue().allowsAttachment(attachmentId)) {
                adapterButton.active = false;
                adapterButton.setTooltips("gui.tacz.refit.adapter_requires_unload");
            }
            this.addRenderableWidget(adapterButton);
            currentY += REFIT_OPTION_BUTTON_HEIGHT + REFIT_OPTION_BUTTON_SPACING;
        }
    }

    /** Sends the selection after re-checking that the screen still owns this player's request. */
    private void sendRefitOption(Inventory inventory, AttachmentType type,
                                 ClientMessageSelectRefitOption.Kind kind, Identifier selection) {
        LocalPlayer player = this.minecraft.player;
        if (player == null || this.minecraft.player != player || !player.isAlive() || player.isSpectator()
                || !canSelectRefitOption() || RefitTransform.getCurrentTransformType() != type) {
            return;
        }
        // The server validates the whole request again; this only keeps the held slot in sync.
        if (this.minecraft.gameMode != null) this.minecraft.gameMode.ensureHasSentCarriedItem();
        currentPage = 0;
        ClientPacketDistributor.sendToServer(new ClientMessageSelectRefitOption(
                inventory.getSelectedSlot(), type, kind, selection));
    }

    private void addAttachmentTypeButtons() {
        LocalPlayer player = this.minecraft.player;
        if (player == null) {
            return;
        }
        IGun iGun = IGun.getIGunOrNull(player.getMainHandItem());
        if (iGun == null) {
            return;
        }
        int startX = this.width - 30;
        int startY = 10;
        Inventory inventory = player.getInventory();
        for (AttachmentType type : AttachmentType.values()) {
            if (type == AttachmentType.NONE) {
                if (RefitTransform.getCurrentTransformType() == AttachmentType.NONE) {
                    TimelessAPI.getGunDisplay(player.getMainHandItem())
                            .map(GunDisplayInstance::getLaserConfig)
                            .ifPresent(laserConfig -> {
                                if (laserConfig.canEdit()) {
                                    // 添加镭射颜色选择器
                                    HSVSliderGroup hsvSliderGroup = new HSVSliderGroup(width - 140, height - 64, 120, 16, inventory, inventory.getSelectedSlot(), AttachmentType.NONE);
                                    this.addRenderableWidget(hsvSliderGroup.getHueSlider());
                                    this.addRenderableWidget(hsvSliderGroup.getSaturationSlider());
                                }
                            });
                }
                continue;
            }
            GunAttachmentSlot button = new GunAttachmentSlot(startX, startY, type, inventory.getSelectedSlot(), inventory, b -> {
                AttachmentType buttonType = ((GunAttachmentSlot) b).getType();
                // 如果这个槽位不允许安装配件，则默认退回概览，不选中槽位。
                if (!((GunAttachmentSlot) b).isAllow()) {
                    if (RefitTransform.changeRefitScreenView(AttachmentType.NONE)) {
                        this.init();
                    }
                    return;
                }
                // 点击的是当前选中的槽位，则退回概览
                if (RefitTransform.getCurrentTransformType() == buttonType && buttonType != AttachmentType.NONE) {
                    if (RefitTransform.changeRefitScreenView(AttachmentType.NONE)) {
                        this.init();
                    }
                    return;
                }
                // 切换选中的槽位。
                if (RefitTransform.changeRefitScreenView(buttonType)) {
                    this.init();
                }
            });
            if (RefitTransform.getCurrentTransformType() == type) {
                button.setSelected(true);
                if (canSelectRefitOption()) {
                    // Variants sit left of the adapter column when both are present.
                    int optionX = width - 32 - REFIT_OPTION_BUTTON_WIDTH;
                    boolean hasAdapters = !SlotAdapterHelper
                            .getAvailableSlotAdapters(player.getMainHandItem(), type).isEmpty();
                    addVariantButtons(type, button.getAttachmentItem(), inventory,
                            hasAdapters ? optionX - REFIT_OPTION_BUTTON_WIDTH - 2 : optionX, 50);
                    addSlotAdapterButtons(type, button.getAttachmentItem(), inventory, optionX, 50);
                }
                // 添加拆卸配件按钮
                RefitUnloadButton unloadButton = new RefitUnloadButton(startX + 5, startY + SLOT_SIZE + 2, b -> {
                    ItemStack attachmentItem = button.getAttachmentItem();
                    if (!attachmentItem.isEmpty()) {
                        int freeSlot = inventory.getFreeSlot();
                        if (freeSlot != -1 || VirtualOemAttachment.isMarked(attachmentItem)) {
                            SoundPlayManager.playerRefitSound(attachmentItem, player, SoundManager.UNINSTALL_SOUND);
                            ClientMessageUnloadAttachment message = new ClientMessageUnloadAttachment(inventory.getSelectedSlot(), RefitTransform.getCurrentTransformType());
                            ClientPacketDistributor.sendToServer(message);
                        } else {
                            player.sendSystemMessage(Component.translatable("gui.tacz.gun_refit.unload.no_space"));
                        }
                    }
                });
                if (!button.getAttachmentItem().isEmpty()) {
                    this.addRenderableWidget(unloadButton);

                    if (button.getAttachmentItem().getItem() instanceof IAttachment iAttachment) {
                        TimelessAPI.getClientAttachmentIndex(iAttachment.getAttachmentId(button.getAttachmentItem()))
                                .map(ClientAttachmentIndex::getLaserConfig)
                                .ifPresent(laserConfig -> {
                                    if (laserConfig.canEdit()) {
                                        // 添加镭射颜色选择器
                                        HSVSliderGroup hsvSliderGroup = new HSVSliderGroup(width - 140, height - 64, 120, 16, inventory, inventory.getSelectedSlot(), type);
                                        this.addRenderableWidget(hsvSliderGroup.getHueSlider());
                                        this.addRenderableWidget(hsvSliderGroup.getSaturationSlider());
                                    }
                                });
                    }
                }
            }
            this.addRenderableWidget(button);
            startX = startX - SLOT_SIZE;
        }
    }

    @Override
    public void onClose() {
        // 关闭界面时，一次性上传所有的染色数据
        LocalPlayer player = this.minecraft.player;
        if (player != null) {
            ItemStack gun = player.getMainHandItem();
            if (player.getMainHandItem().getItem() instanceof IGun) {
                ClientMessageLaserColor message = new ClientMessageLaserColor(gun, player.getInventory().getSelectedSlot());
                ClientPacketDistributor.sendToServer(message);
            }
        }
        super.onClose();
    }

    public static void refresh() {
        if (net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof GunRefitScreen screen) {
            screen.init();
        }
    }

    private void switchHideButton() {
        HIDE_GUN_PROPERTY_DIAGRAMS = !HIDE_GUN_PROPERTY_DIAGRAMS;
        this.init();
    }
}
