package com.bioforge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 玩家生物面板：198×232 大尺寸 GUI，6 普通基因槽 + 1 隐藏槽 + 四维体质双向进度条。
 * 体质以 0 为中心：正值向右绿色填充，负值向左红色填充。
 * 第 7 槽是隐藏槽，满 6 槽后再用潜力开放药 10 次解锁；装入基因即触发排异（受伤翻倍）。
 */
public class PlayerBioScreen extends AbstractContainerScreen<PlayerBioMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "textures/gui/player_bio.png");
    private static final String[] STAT_LABEL = {
            "gui.bioforge.player_bio.strength",
            "gui.bioforge.player_bio.luck",
            "gui.bioforge.player_bio.focus",
            "gui.bioforge.player_bio.immunity"
    };
    private static final int POSITIVE_FILL = 0xFF2E7D32;
    private static final int POSITIVE_EDGE = 0xFF81C784;
    private static final int NEGATIVE_FILL = 0xFFC62828;
    private static final int NEGATIVE_EDGE = 0xFFE57373;
    private static final int LOCKED_SLOT = 0xB08B8B8B;
    private static final int LOCKED_INNER = 0x90606060;
    private static final int HIDDEN_LOCKED = 0xB0675AA8;
    private static final int HIDDEN_INNER = 0x90403070;

    public PlayerBioScreen(PlayerBioMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = PlayerBioLayout.GUI_WIDTH;
        this.imageHeight = PlayerBioLayout.GUI_HEIGHT;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, this.leftPos, this.topPos, 0F, 0F,
                this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);

        // 体质进度条：中线由贴图绘制，这里只填充动态部分。
        for (int i = 0; i < ConstitutionRules.STAT_IDS.length; i++) {
            int value = menu.effectiveStat(i);
            if (value == 0) continue;
            int x0 = this.leftPos + PlayerBioLayout.barStartX(value);
            int x1 = this.leftPos + PlayerBioLayout.barEndX(value);
            int y = this.topPos + PlayerBioLayout.barY(i);
            int fill = value > 0 ? POSITIVE_FILL : NEGATIVE_FILL;
            int edge = value > 0 ? POSITIVE_EDGE : NEGATIVE_EDGE;
            graphics.fill(x0, y, x1, y + PlayerBioLayout.BAR_HEIGHT - 1, fill);
            graphics.fill(x0, y, x1, y + 1, edge);
        }

        // 未解锁基因槽盖暗板 + 锁标记；隐藏槽用紫色区分。
        for (int i = 0; i < PlayerBioData.GENE_SLOTS; i++) {
            if (menu.isGeneSlotUnlocked(i)) continue;
            boolean hidden = i == ConstitutionRules.HIDDEN_SLOT;
            int x = PlayerBioLayout.geneX(i);
            int y = PlayerBioLayout.GENE_Y;
            graphics.fill(this.leftPos + x - 1, this.topPos + y - 1,
                    this.leftPos + x + 17, this.topPos + y + 17,
                    hidden ? HIDDEN_LOCKED : LOCKED_SLOT);
            graphics.fill(this.leftPos + x, this.topPos + y,
                    this.leftPos + x + 16, this.topPos + y + 16,
                    hidden ? HIDDEN_INNER : LOCKED_INNER);
            graphics.drawString(this.font, hidden ? "?" : "×",
                    this.leftPos + x + 6, this.topPos + y + 5, 0xD0D0D0, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(this.font,
                Component.translatable("gui.bioforge.player_bio.genes", menu.unlockedSlots()),
                12, PlayerBioLayout.GENE_LABEL_Y, 0x404040, false);

        // 隐藏槽状态与计数：满 6 槽后每用一次潜力开放药累计 1，满 10 次解锁第 7 槽。
        Component hidden = menu.hiddenUnlocked()
                ? Component.translatable("gui.bioforge.player_bio.hidden.open")
                : Component.translatable("gui.bioforge.player_bio.hidden.locked",
                        menu.overflowUses(), ConstitutionRules.HIDDEN_UNLOCK_USES);
        graphics.drawString(this.font, hidden, 96, PlayerBioLayout.GENE_LABEL_Y,
                menu.hiddenUnlocked() ? 0x6A1B9A : 0x606060, false);
        if (menu.overloaded()) {
            graphics.drawString(this.font,
                    Component.translatable("gui.bioforge.player_bio.overload"),
                    172, PlayerBioLayout.GENE_LABEL_Y, 0xC62828, false);
        }

        // 每个基因槽上方标出对应的按键数字：隐藏槽未解锁时灰色。
        for (int i = 0; i < PlayerBioData.GENE_SLOTS; i++) {
            int color = menu.isGeneSlotUnlocked(i) ? 0x404040 : 0x9E9E9E;
            graphics.drawString(this.font, Component.literal(String.valueOf(i + 1)),
                    PlayerBioLayout.geneX(i) + 6, PlayerBioLayout.GENE_KEY_LABEL_Y,
                    color, false);
        }

        for (int i = 0; i < ConstitutionRules.STAT_IDS.length; i++) {
            int value = menu.effectiveStat(i);
            int color = value > 0 ? 0x2E7D32 : value < 0 ? 0xC62828 : 0x606060;
            String sign = value > 0 ? "+" : "";
            int y = PlayerBioLayout.statLabelY(i);
            graphics.drawString(this.font,
                    Component.translatable(STAT_LABEL[i]),
                    PlayerBioLayout.STAT_LABEL_X, y, 0x404040, false);
            graphics.drawString(this.font,
                    Component.literal(sign + value),
                    PlayerBioLayout.VALUE_X, y, color, false);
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
            if (slot.index == ConstitutionRules.HIDDEN_SLOT && !menu.hiddenUnlocked()) {
                graphics.renderTooltip(this.font,
                        Component.translatable("gui.bioforge.player_bio.slot.hidden"), mouseX, mouseY);
            } else {
                graphics.renderTooltip(this.font,
                        Component.translatable("gui.bioforge.player_bio.slot.gene"), mouseX, mouseY);
            }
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
            return new int[]{PlayerBioLayout.geneX(index), PlayerBioLayout.GENE_Y};
        }
        int playerSlot = index - PlayerBioData.GENE_SLOTS;
        if (playerSlot < 27) {
            return new int[]{
                    PlayerBioLayout.INV_X0 + (playerSlot % 9) * PlayerBioLayout.INV_STEP,
                    PlayerBioLayout.INV_Y0 + (playerSlot / 9) * PlayerBioLayout.INV_STEP};
        }
        if (playerSlot < 36) {
            return new int[]{
                    PlayerBioLayout.INV_X0 + (playerSlot - 27) * PlayerBioLayout.INV_STEP,
                    PlayerBioLayout.HOTBAR_Y};
        }
        return null;
    }
}
