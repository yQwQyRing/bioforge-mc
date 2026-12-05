package com.bioforge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 单方块质粒构建仪 GUI：质粒槽 → 3~5 基因槽 → 缓冲液 + 限制酶 → 重组质粒。
 *
 * <p>提示框不再依赖父类默认绘制路径：本屏幕自己找出鼠标下的槽位，
 * 分别显示手持物品、槽内物品与空槽用途，确保悬停一定有反馈。
 */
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

        int maxTicks = Math.max(1, menu.getMaxTicks());
        int ratio = Math.min(maxTicks, Math.max(0, menu.getProgress()));
        int width = ratio * 76 / maxTicks;
        if (width > 0) {
            // 原版熔炉式的橙黄进度填充，画在凹槽轨道内。
            graphics.fill(this.leftPos + 57, this.topPos + 59,
                    this.leftPos + 57 + width, this.topPos + 65, 0xFFD48633);
        }

        // 未解锁的基因槽盖一层暗板：看得见「还有槽位」，但不能放东西。
        int visible = menu.getVisibleGeneSlots();
        for (int i = visible; i < GENE_X.length; i++) {
            int x = GENE_X[i];
            graphics.fill(this.leftPos + x - 1, this.topPos + GENE_Y - 1,
                    this.leftPos + x + 18, this.topPos + GENE_Y + 18, 0xB08B8B8B);
            graphics.fill(this.leftPos + x, this.topPos + GENE_Y,
                    this.leftPos + x + 17, this.topPos + GENE_Y + 17, 0x90606060);
            graphics.drawString(this.font, Component.literal("?"),
                    this.leftPos + x + 6, this.topPos + GENE_Y + 5, 0xD0D0D0, false);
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
                    8, 74, 0x606060, false);
            return;
        }
        graphics.drawString(this.font,
                Component.translatable("gui.bioforge.gene_editor.genes", visible),
                8, 74, 0x404040, false);
        String reagentKey = menu.getMode() == GeneEditorBlockEntity.MODE_TRANSFORM
                ? "gui.bioforge.gene_editor.reagent.culture"
                : menu.getMode() == GeneEditorBlockEntity.MODE_SELECT
                        ? "gui.bioforge.gene_editor.reagent.none"
                        : "gui.bioforge.gene_editor.reagent.recombine";
        graphics.drawString(this.font, Component.translatable(reagentKey),
                92, 74, 0x404040, false);
    }

    /** 兜底：父类默认提示由本类统一接管，避免同一帧画出两层提示框。 */
    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        // 提示统一在 render() 末尾的 renderMachineTooltip() 中绘制。
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderMachineTooltip(graphics, mouseX, mouseY);
    }

    private void renderMachineTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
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
            return;
        }

        if (slot.index < GeneEditorBlockEntity.SLOT_COUNT) {
            graphics.renderTooltip(this.font, slotHint(slot.index), mouseX, mouseY);
        }
    }

    /** 传入 stack 变量的重载会保留物品上下文，自定义 tooltip 行也会一并显示。 */
    private void showStackTooltip(GuiGraphics graphics, ItemStack stack, int mouseX, int mouseY) {
        graphics.renderTooltip(this.font, getTooltipFromContainerItem(stack),
                stack.getTooltipImage(), stack, mouseX, mouseY);
    }

    /**
     * 直接按菜单里的槽位坐标找鼠标下的槽，不依赖 Slot 的悬停 API
     * （1.21.1 没有 isMouseOver(int,int) 重载）。机器槽与玩家背包坐标在菜单里固定。
     */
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
        if (index < GeneEditorBlockEntity.SLOT_COUNT) {
            switch (index) {
                case GeneEditorBlockEntity.SLOT_PRIMARY: return new int[]{8, 32};
                case GeneEditorBlockEntity.SLOT_GENE1: return new int[]{44, 32};
                case GeneEditorBlockEntity.SLOT_GENE2: return new int[]{68, 32};
                case GeneEditorBlockEntity.SLOT_GENE3: return new int[]{92, 32};
                case GeneEditorBlockEntity.SLOT_GENE4: return new int[]{116, 32};
                case GeneEditorBlockEntity.SLOT_GENE5: return new int[]{140, 32};
                case GeneEditorBlockEntity.SLOT_BUFFER: return new int[]{8, 54};
                case GeneEditorBlockEntity.SLOT_ENZYME: return new int[]{32, 54};
                case GeneEditorBlockEntity.SLOT_OUTPUT: return new int[]{140, 54};
                default: return null;
            }
        }
        int playerSlot = index - GeneEditorBlockEntity.SLOT_COUNT;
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
            case GeneEditorBlockEntity.SLOT_PRIMARY:
                return Component.translatable("gui.bioforge.gene_editor.slot.primary");
            case GeneEditorBlockEntity.SLOT_GENE1:
            case GeneEditorBlockEntity.SLOT_GENE2:
            case GeneEditorBlockEntity.SLOT_GENE3:
            case GeneEditorBlockEntity.SLOT_GENE4:
            case GeneEditorBlockEntity.SLOT_GENE5:
                return Component.translatable("gui.bioforge.gene_editor.slot.gene");
            case GeneEditorBlockEntity.SLOT_BUFFER:
                return Component.translatable("gui.bioforge.gene_editor.slot.buffer");
            case GeneEditorBlockEntity.SLOT_ENZYME:
                return Component.translatable("gui.bioforge.gene_editor.slot.enzyme");
            case GeneEditorBlockEntity.SLOT_OUTPUT:
                return Component.translatable("gui.bioforge.gene_editor.slot.output");
            default:
                return Component.empty();
        }
    }
}
