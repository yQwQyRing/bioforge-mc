package com.bioforge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 玩家生物面板：基因片段插槽 + 四维体质（相对值，正绿负红）。 */
public class PlayerBioScreen extends AbstractContainerScreen<PlayerBioMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "textures/gui/player_bio.png");
    private static final int[] GENE_X = {8, 26, 44, 62, 80, 98};
    private static final int GENE_Y = 32;
    private static final String[] STAT_LABEL = {
            "gui.bioforge.player_bio.strength",
            "gui.bioforge.player_bio.luck",
            "gui.bioforge.player_bio.focus",
            "gui.bioforge.player_bio.immunity"
    };

    public PlayerBioScreen(PlayerBioMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, this.leftPos, this.topPos, 0F, 0F,
                this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);

        // 未解锁基因槽盖暗板 + 锁标记。
        for (int i = menu.unlockedSlots(); i < PlayerBioData.GENE_SLOTS; i++) {
            int x = GENE_X[i];
            graphics.fill(this.leftPos + x - 1, this.topPos + GENE_Y - 1,
                    this.leftPos + x + 17, this.topPos + GENE_Y + 17, 0xB08B8B8B);
            graphics.fill(this.leftPos + x, this.topPos + GENE_Y,
                    this.leftPos + x + 16, this.topPos + GENE_Y + 16, 0x90606060);
            graphics.drawString(this.font, "×",
                    this.leftPos + x + 6, this.topPos + GENE_Y + 5, 0xD0D0D0, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(this.font,
                Component.translatable("gui.bioforge.player_bio.genes", menu.unlockedSlots()),
                8, 20, 0x404040, false);

        for (int i = 0; i < ConstitutionRules.STAT_IDS.length; i++) {
            int value = menu.effectiveStat(i);
            int color = value > 0 ? 0x2E7D32 : value < 0 ? 0xC62828 : 0x606060;
            String sign = value > 0 ? "+" : "";
            graphics.drawString(this.font,
                    Component.translatable(STAT_LABEL[i]), 8, 56 + i * 11, 0x404040, false);
            graphics.drawString(this.font,
                    Component.literal(sign + value), 92, 56 + i * 11, color, false);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        // 提示统一在 render() 末尾绘制，避免双层提示框。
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
        } else if (slot.index < PlayerBioData.GENE_SLOTS) {
            graphics.renderTooltip(this.font,
                    Component.translatable("gui.bioforge.player_bio.slot.gene"), mouseX, mouseY);
        }
    }

    private void showStackTooltip(GuiGraphics graphics, ItemStack stack, int mouseX, int mouseY) {
        graphics.renderTooltip(this.font, getTooltipFromContainerItem(stack),
                stack.getTooltipImage(), stack, mouseX, mouseY);
    }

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
        if (index < PlayerBioData.GENE_SLOTS) {
            return new int[]{GENE_X[index], GENE_Y};
        }
        int playerSlot = index - PlayerBioData.GENE_SLOTS;
        if (playerSlot < 27) {
            return new int[]{8 + (playerSlot % 9) * 18, 84 + (playerSlot / 9) * 18};
        }
        if (playerSlot < 36) {
            return new int[]{8 + (playerSlot - 27) * 18, 142};
        }
        return null;
    }
}
