package com.bioforge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 六台加工机器共用的 GUI：原版灰阶风格 + 自带悬停提示。 */
public class ProcessorScreen extends AbstractContainerScreen<ProcessorMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "textures/gui/processor.png");

    public ProcessorScreen(ProcessorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // 显式给出纹理尺寸，避免 7 参数重载按 256x256 采样导致 GUI 被裁切放大。
        graphics.blit(BACKGROUND, this.leftPos, this.topPos, 0F, 0F,
                this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);

        int maxTicks = Math.max(1, menu.getMaxTicks());
        int ratio = Math.min(maxTicks, Math.max(0, menu.getProgress()));
        int width = ratio * 90 / maxTicks;
        if (width > 0) {
            graphics.fill(this.leftPos + 42, this.topPos + 54,
                    this.leftPos + 42 + width, this.topPos + 62, 0xFFD48633);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(this.font,
                Component.translatable("gui.bioforge.progress", menu.getProgress(), menu.getMaxTicks()),
                42, 44, 0x404040, false);
        graphics.drawString(this.font,
                Component.translatable("gui.bioforge.slots"),
                8, 72, 0x404040, false);
    }

    /** 提示由 render() 统一绘制，避免与父类默认路径重复。 */
    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        ItemStack carried = this.menu.getCarried();
        if (!carried.isEmpty()) {
            showStackTooltip(graphics, carried, mouseX, mouseY);
            return;
        }
        Slot slot = slotAt(mouseX, mouseY);
        if (slot == null) return;
        ItemStack stack = slot.getItem();
        if (!stack.isEmpty()) {
            showStackTooltip(graphics, stack, mouseX, mouseY);
        } else if (slot.index < ProcessorBlockEntity.SLOT_COUNT) {
            graphics.renderTooltip(this.font, slotHint(slot.index), mouseX, mouseY);
        }
    }

    private void showStackTooltip(GuiGraphics graphics, ItemStack stack, int mouseX, int mouseY) {
        graphics.renderTooltip(this.font, getTooltipFromContainerItem(stack),
                stack.getTooltipImage(), stack, mouseX, mouseY);
    }

    /** 1.21.1 的 Slot 没有 isMouseOver(int,int)，按菜单固定坐标判定。 */
    private Slot slotAt(int mouseX, int mouseY) {
        int localX = mouseX - this.leftPos;
        int localY = mouseY - this.topPos;
        for (int i = 0; i < this.menu.slots.size(); i++) {
            int[] pos = slotPosition(i);
            if (pos != null && localX >= pos[0] - 1 && localX <= pos[0] + 17
                    && localY >= pos[1] - 1 && localY <= pos[1] + 17) {
                return this.menu.slots.get(i);
            }
        }
        return null;
    }

    private static int[] slotPosition(int index) {
        if (index < ProcessorBlockEntity.SLOT_COUNT) {
            switch (index) {
                case ProcessorBlockEntity.SLOT_INPUT: return new int[]{44, 34};
                case ProcessorBlockEntity.SLOT_REAGENT: return new int[]{80, 34};
                case ProcessorBlockEntity.SLOT_OUTPUT: return new int[]{116, 34};
                case ProcessorBlockEntity.SLOT_BYPRODUCT: return new int[]{116, 70};
                default: return null;
            }
        }
        int playerSlot = index - ProcessorBlockEntity.SLOT_COUNT;
        if (playerSlot < 27) {
            return new int[]{8 + (playerSlot % 9) * 18, 84 + (playerSlot / 9) * 18};
        }
        if (playerSlot < 36) {
            return new int[]{8 + (playerSlot - 27) * 18, 142};
        }
        return null;
    }

    private static Component slotHint(int index) {
        switch (index) {
            case ProcessorBlockEntity.SLOT_INPUT:
                return Component.translatable("gui.bioforge.processor.slot.input");
            case ProcessorBlockEntity.SLOT_REAGENT:
                return Component.translatable("gui.bioforge.processor.slot.reagent");
            case ProcessorBlockEntity.SLOT_OUTPUT:
                return Component.translatable("gui.bioforge.processor.slot.output");
            case ProcessorBlockEntity.SLOT_BYPRODUCT:
                return Component.translatable("gui.bioforge.processor.slot.byproduct");
            default:
                return Component.empty();
        }
    }
}
