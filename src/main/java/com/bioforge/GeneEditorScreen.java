package com.bioforge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** 单方块基因编辑器 GUI：质粒槽 → 3~5 基因槽 → 缓冲液 + 限制酶 → 重组质粒。 */
public class GeneEditorScreen extends AbstractContainerScreen<GeneEditorMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "textures/gui/gene_editor.png");
    private static final int[] GENE_X = {44, 68, 92, 116, 140};
    private static final int GENE_Y = 32;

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
        int width = ratio * 76 / maxTicks;
        if (width > 0) {
            graphics.fill(this.leftPos + 56, this.topPos + 58,
                    this.leftPos + 56 + width, this.topPos + 66, 0xFF57A05A);
        }

        // 未解锁的基因槽盖一层暗板：看得见「还有槽位」，但不能放东西。
        int visible = menu.getVisibleGeneSlots();
        for (int i = visible; i < GENE_X.length; i++) {
            int x = GENE_X[i];
            graphics.fill(this.leftPos + x - 1, this.topPos + GENE_Y - 1,
                    this.leftPos + x + 18, this.topPos + GENE_Y + 18, 0xD0262A2E);
            graphics.drawString(this.font, Component.literal("?"),
                    this.leftPos + x + 6, this.topPos + GENE_Y + 5, 0x909090, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(this.font,
                Component.translatable("gui.bioforge.gene_editor.mode." + menu.getMode()),
                8, 23, 0x404040, false);

        int visible = menu.getVisibleGeneSlots();
        if (visible == 0) {
            graphics.drawString(this.font,
                    Component.translatable("gui.bioforge.gene_editor.locked"),
                    8, 74, 0x6B6B6B, false);
            return;
        }
        graphics.drawString(this.font,
                Component.translatable("gui.bioforge.gene_editor.genes", visible),
                8, 74, 0x2E7D32, false);
        String reagentKey = menu.getMode() == GeneEditorBlockEntity.MODE_TRANSFORM
                ? "gui.bioforge.gene_editor.reagent.culture"
                : menu.getMode() == GeneEditorBlockEntity.MODE_SELECT
                        ? "gui.bioforge.gene_editor.reagent.none"
                        : "gui.bioforge.gene_editor.reagent.recombine";
        graphics.drawString(this.font, Component.translatable(reagentKey),
                92, 74, 0x404040, false);
    }
}
