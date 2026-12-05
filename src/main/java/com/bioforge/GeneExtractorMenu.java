package com.bioforge;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 基因提取器菜单：组织样本 + 产物槽，按钮选择要提取的性状。 */
public class GeneExtractorMenu extends AbstractContainerMenu {
    private static final int MACHINE_END = GeneExtractorBlockEntity.SLOT_COUNT;
    private static final int MAIN_END = MACHINE_END + 27;
    private static final int HOTBAR_END = MAIN_END + 9;

    private final GeneExtractorBlockEntity extractor;
    private final ContainerLevelAccess access;

    public GeneExtractorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, null, extraData.readBlockPos());
    }

    public GeneExtractorMenu(int containerId, Inventory playerInventory, GeneExtractorBlockEntity extractor) {
        this(containerId, playerInventory, extractor, extractor.getBlockPos());
    }

    private GeneExtractorMenu(int containerId, Inventory playerInventory,
                              GeneExtractorBlockEntity extractor, BlockPos pos) {
        super(BioForgeMod.GENE_EXTRACTOR_MENU.get(), containerId);
        this.extractor = extractor;
        this.access = extractor == null
                ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(extractor.getLevel(), pos);

        Container container = extractor == null
                ? new SimpleContainer(GeneExtractorBlockEntity.SLOT_COUNT)
                : extractor;

        addSlot(new Slot(container, GeneExtractorBlockEntity.SLOT_INPUT, 44, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(BioForgeMod.TISSUE_SAMPLE.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addSlot(new Slot(container, GeneExtractorBlockEntity.SLOT_OUTPUT, 100, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        return extractor != null && extractor.extract(buttonId);
    }

    @Override
    public boolean stillValid(Player player) {
        if (extractor == null) return true;
        return AbstractContainerMenu.stillValid(access, player, extractor.getBlockState().getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack raw = slot.getItem();
        ItemStack result = raw.copy();

        if (slotIndex < MACHINE_END) {
            if (!moveItemStackTo(raw, MACHINE_END, HOTBAR_END, true)) return ItemStack.EMPTY;
        } else if (slotIndex < MAIN_END) {
            if (!moveItemStackTo(raw, 0, MACHINE_END, false)
                    && !moveItemStackTo(raw, MAIN_END, HOTBAR_END, false)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(raw, 0, MACHINE_END, false)
                    && !moveItemStackTo(raw, MACHINE_END, MAIN_END, false)) return ItemStack.EMPTY;
        }

        if (raw.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return result;
    }
}
