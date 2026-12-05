package com.bioforge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** 基因编辑器 GUI：显示结构连接数、工作模式、三个基因槽与进度。 */
public class GeneEditorScreen extends AbstractContainerScreen<GeneEditorMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "textures/gui/gene_editor.png");

    public GeneEditorScreen(GeneEditorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, this.leftPos, this.topPos, 0F, 0F,
                this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);

        int maxTicks = menu.getMaxTicks();
        int ratio = Math.min(maxTicks, Math.max(0, menu.getProgress()));
        int width = ratio * 80 / maxTicks;
        if (width > 0) {
            graphics.fill(this.leftPos + 44, this.topPos + 66,
                    this.leftPos + 44 + width, this.topPos + 72, 0xFF57A05A);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(this.font,
                Component.translatable("gui.bioforge.gene_editor.mode." + menu.getMode()),
                8, 23, 0x404040, false);
        int invalid = menu.getStructureInvalid();
        if (menu.isAssembled()) {
            graphics.drawString(this.font,
                    Component.translatable("gui.bioforge.gene_editor.assembled"),
                    44, 75, 0x2E7D32, false);
        } else {
            graphics.drawString(this.font,
                    Component.translatable("gui.bioforge.gene_editor.incomplete", invalid),
                    44, 75, 0xB71C1C, false);
        }
    }
}
