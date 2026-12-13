package com.bioforge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** 发酵控制器 GUI：左三槽投料、右上启动按钮、底部罐组与培养液状态。 */
public class BioreactorScreen extends AbstractContainerScreen<BioreactorMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "textures/gui/bioreactor.png");

    /** 启动/停止按钮在 GUI 内的局部矩形：x, y, 宽, 高。 */
    private static final int BUTTON_X = 112;
    private static final int BUTTON_Y = 28;
    private static final int BUTTON_W = 56;
    private static final int BUTTON_H = 20;

    public BioreactorScreen(BioreactorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 184;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, this.leftPos, this.topPos, 0F, 0F,
                this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);

        int maxTicks = Math.max(1, menu.getMaxTicks());
        int ratio = Math.min(maxTicks, Math.max(0, menu.getProgress()));
        int width = ratio * 72 / maxTicks;
        if (width > 0) {
            graphics.fill(this.leftPos + 26, this.topPos + 60,
                    this.leftPos + 26 + width, this.topPos + 68, 0xFFD48633);
        }

        int broth = Math.max(0, Math.min(menu.getCapacityMb(), menu.getBrothMb()));
        int capacity = Math.max(1, menu.getCapacityMb());
        int brothWidth = broth * 72 / capacity;
        if (brothWidth > 0) {
            graphics.fill(this.leftPos + 26, this.topPos + 78,
                    this.leftPos + 26 + brothWidth, this.topPos + 86, 0xFF3E8FD0);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(this.font, Component.translatable("gui.bioforge.bioreactor.slots"),
                8, 20, 0x404040, false);

        String stateKey = menu.isRunning()
                ? "gui.bioforge.bioreactor.state.running"
                : menu.canStart()
                        ? "gui.bioforge.bioreactor.state.ready"
                        : "gui.bioforge.bioreactor.state.idle";
        graphics.drawString(this.font, Component.translatable(stateKey),
                8, 99, menu.isRunning() ? 0x2E7D32 : 0x606060, false);

        graphics.drawString(this.font,
                Component.translatable("gui.bioforge.bioreactor.tanks", menu.getTankCount(),
                        FermentationClusterRules.MAX_TANKS),
                8, 111, 0x404040, false);
        graphics.drawString(this.font,
                Component.translatable("gui.bioforge.bioreactor.broth", menu.getBrothMb(),
                        menu.getCapacityMb()),
                8, 123, 0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isInsideButton(mouseX, mouseY)) {
            PacketDistributor.sendToServer(new BioreactorControlPayload(menu.getControllerPos()));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean isInsideButton(double mouseX, double mouseY) {
        int localX = (int) mouseX - this.leftPos;
        int localY = (int) mouseY - this.topPos;
        return localX >= BUTTON_X && localX < BUTTON_X + BUTTON_W
                && localY >= BUTTON_Y && localY < BUTTON_Y + BUTTON_H;
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        // 提示统一由 render() 末尾绘制，避免同一帧叠两层。
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderSlotTooltip(graphics, mouseX, mouseY);
        renderButtonLabel(graphics);
    }

    private void renderButtonLabel(GuiGraphics graphics) {
        String label = menu.isRunning()
                ? "gui.bioforge.bioreactor.button.stop"
                : "gui.bioforge.bioreactor.button.start";
        Component text = Component.translatable(label);
        int textWidth = this.font.width(text);
        graphics.drawString(this.font, text,
                this.leftPos + BUTTON_X + (BUTTON_W - textWidth) / 2,
                this.topPos + BUTTON_Y + 6, 0xFFFFFF, false);
    }

    private void renderSlotTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        ItemStack carried = this.menu.getCarried();
        if (!carried.isEmpty()) {
            graphics.renderTooltip(this.font, getTooltipFromContainerItem(carried),
                    carried.getTooltipImage(), carried, mouseX, mouseY);
            return;
        }
        Slot slot = slotAt(mouseX, mouseY);
        if (slot == null || !slot.getItem().isEmpty()) return;
        if (slot.index >= BioreactorControllerBlockEntity.SLOT_COUNT) return;
        graphics.renderTooltip(this.font, slotHint(slot.index), mouseX, mouseY);
    }

    private Slot slotAt(int mouseX, int mouseY) {
        int localX = mouseX - this.leftPos;
        int localY = mouseY - this.topPos;
        for (Slot slot : this.menu.slots) {
            int[] pos = slotPosition(slot.index);
            if (pos != null && localX >= pos[0] - 1 && localX <= pos[0] + 17
                    && localY >= pos[1] - 1 && localY <= pos[1] + 17) {
                return slot;
            }
        }
        return null;
    }

    private static int[] slotPosition(int index) {
        if (index == BioreactorControllerBlockEntity.SLOT_BROTH) return new int[]{26, 34};
        if (index == BioreactorControllerBlockEntity.SLOT_BLADE) return new int[]{62, 34};
        if (index == BioreactorControllerBlockEntity.SLOT_STRAIN) return new int[]{98, 34};
        if (index == BioreactorControllerBlockEntity.SLOT_OUTPUT) return new int[]{140, 54};
        int playerSlot = index - BioreactorControllerBlockEntity.SLOT_COUNT;
        if (playerSlot < 27) {
            return new int[]{8 + (playerSlot % 9) * 18, 92 + (playerSlot / 9) * 18};
        }
        if (playerSlot < 36) {
            return new int[]{8 + (playerSlot - 27) * 18, 150};
        }
        return null;
    }

    private static Component slotHint(int index) {
        return switch (index) {
            case BioreactorControllerBlockEntity.SLOT_BROTH ->
                    Component.translatable("gui.bioforge.bioreactor.slot.broth");
            case BioreactorControllerBlockEntity.SLOT_BLADE ->
                    Component.translatable("gui.bioforge.bioreactor.slot.blade");
            case BioreactorControllerBlockEntity.SLOT_STRAIN ->
                    Component.translatable("gui.bioforge.bioreactor.slot.strain");
            case BioreactorControllerBlockEntity.SLOT_OUTPUT ->
                    Component.translatable("gui.bioforge.bioreactor.slot.output");
            default -> Component.empty();
        };
    }
}
