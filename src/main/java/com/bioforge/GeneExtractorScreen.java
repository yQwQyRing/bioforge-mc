package com.bioforge;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 基因提取器界面：放入组织样本后，按钮列出该生物可提取的基因性状。 */
public class GeneExtractorScreen extends AbstractContainerScreen<GeneExtractorMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(BioForgeMod.MODID, "textures/gui/gene_extractor.png");
    private final List<Button> optionButtons = new ArrayList<>();

    public GeneExtractorScreen(GeneExtractorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        optionButtons.clear();
        for (int i = 0; i < 2; i++) {
            final int index = i;
            Button button = Button.builder(Component.literal("—"), pressed -> {
                if (Minecraft.getInstance().getConnection() != null) {
                    Minecraft.getInstance().getConnection().send(
                            new ServerboundContainerButtonClickPacket(this.menu.containerId, index));
                }
            }).pos(this.leftPos + 20 + i * 72, this.topPos + 56).size(66, 20).build();
            addRenderableWidget(button);
            optionButtons.add(button);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, this.leftPos, this.topPos, 0F, 0F,
                this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        ItemStack sample = this.menu.getSlot(GeneExtractorBlockEntity.SLOT_INPUT).getItem();
        Component hint = sample.is(BioForgeMod.TISSUE_SAMPLE.get())
                ? Component.translatable("gui.bioforge.gene_extractor.choose")
                : Component.translatable("gui.bioforge.gene_extractor.empty");
        graphics.drawString(this.font, hint, 8, 22, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        updateButtons();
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
        } else if (slot.index < GeneExtractorBlockEntity.SLOT_COUNT) {
            graphics.renderTooltip(this.font,
                    slot.index == GeneExtractorBlockEntity.SLOT_INPUT
                            ? Component.translatable("gui.bioforge.gene_extractor.slot.input")
                            : Component.translatable("gui.bioforge.gene_extractor.slot.output"),
                    mouseX, mouseY);
        }
    }

    private void updateButtons() {
        ItemStack sample = this.menu.getSlot(GeneExtractorBlockEntity.SLOT_INPUT).getItem();
        String source = sample.is(BioForgeMod.TISSUE_SAMPLE.get())
                ? sample.getOrDefault(ModDataComponents.GENE_SOURCE.get(), "") : "";
        List<String> options = GeneTraitRules.options(source);
        for (int i = 0; i < optionButtons.size(); i++) {
            Button button = optionButtons.get(i);
            button.visible = !source.isEmpty() && i < options.size();
            if (button.visible) {
                button.setMessage(Component.literal(GeneTraitRules.label(options.get(i))));
            }
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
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
        if (index < GeneExtractorBlockEntity.SLOT_COUNT) {
            return index == GeneExtractorBlockEntity.SLOT_INPUT
                    ? new int[]{44, 34} : new int[]{100, 34};
        }
        int playerSlot = index - GeneExtractorBlockEntity.SLOT_COUNT;
        if (playerSlot < 27) {
            return new int[]{8 + (playerSlot % 9) * 18, 84 + (playerSlot / 9) * 18};
        }
        if (playerSlot < 36) {
            return new int[]{8 + (playerSlot - 27) * 18, 142};
        }
        return null;
    }
}
