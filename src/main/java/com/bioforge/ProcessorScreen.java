package com.bioforge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** 加工机器 GUI：显示输入/试剂/产物/副产物槽与处理进度。 */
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
        // 必须显式声明纹理尺寸：7 参数重载默认按 256x256 采样，会把 176x166 的贴图
        // 只取左上角一部分再放大，造成 GUI 显示不全、看起来过大。
        graphics.blit(BACKGROUND, this.leftPos, this.topPos, 0F, 0F,
                this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);

        int maxTicks = Math.max(1, menu.getMaxTicks());
        int ratio = Math.min(maxTicks, Math.max(0, menu.getProgress()));
        int width = ratio * 90 / maxTicks;
        if (width > 0) {
            graphics.fill(this.leftPos + 42, this.topPos + 54,
                    this.leftPos + 42 + width, this.topPos + 62, 0xFF57A05A);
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
                8, 72, 0x606060, false);
    }
}
