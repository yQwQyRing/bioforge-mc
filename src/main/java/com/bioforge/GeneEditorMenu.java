package com.bioforge;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 基因编辑器菜单：6 个机器槽 + 玩家背包与快捷栏。
 * 进度、工作模式、处理时长与结构连接数通过 DataSlot 同步。
 */
public class GeneEditorMenu extends AbstractContainerMenu {
    private final GeneEditorBlockEntity editor;
    private final ContainerLevelAccess access;
    private int progress = 0;
    private int mode = GeneEditorBlockEntity.MODE_NONE;
    private int maxTicks = 1;
    /** 0=已组装，>0=缺失格数，-1=尚未校验。 */
    private int structureInvalid = -1;
    private int assembled = 0;

    public GeneEditorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, null, extraData.readBlockPos());
    }

    public GeneEditorMenu(int containerId, Inventory playerInventory, GeneEditorBlockEntity editor) {
        this(containerId, playerInventory, editor, editor.getBlockPos());
    }

    private GeneEditorMenu(int containerId, Inventory playerInventory, GeneEditorBlockEntity editor, BlockPos pos) {
        super(BioForgeMod.GENE_EDITOR_MENU.get(), containerId);
        this.editor = editor;
        this.access = editor == null
                ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(editor.getLevel(), pos);

        Container container = editor == null ? new SimpleContainer(GeneEditorBlockEntity.SLOT_COUNT) : editor;

        addSlot(limitedSlot(container, GeneEditorBlockEntity.SLOT_PRIMARY, 8, 32));
        addSlot(limitedSlot(container, GeneEditorBlockEntity.SLOT_GENE1, 44, 32));
        addSlot(limitedSlot(container, GeneEditorBlockEntity.SLOT_GENE2, 68, 32));
        addSlot(limitedSlot(container, GeneEditorBlockEntity.SLOT_GENE3, 92, 32));
        addSlot(limitedSlot(container, GeneEditorBlockEntity.SLOT_REAGENT, 8, 62));
        addSlot(new Slot(container, GeneEditorBlockEntity.SLOT_OUTPUT, 140, 46) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return editor == null ? progress : editor.progress;
            }

            @Override
            public void set(int value) {
                progress = value;
                if (editor != null) editor.progress = value;
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return editor == null ? mode : editor.mode();
            }

            @Override
            public void set(int value) {
                mode = value;
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return editor == null ? maxTicks : Math.max(1, editor.processingTicks());
            }

            @Override
            public void set(int value) {
                maxTicks = value;
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return editor == null ? structureInvalid : editor.countInvalidBlocks();
            }

            @Override
            public void set(int value) {
                structureInvalid = value;
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return editor == null ? assembled : (editor.isAssembled() ? 1 : 0);
            }

            @Override
            public void set(int value) {
                assembled = value;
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

    private Slot limitedSlot(Container container, int slotIndex, int x, int y) {
        return new Slot(container, slotIndex, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                if (editor == null) {
                    return slotIndex != GeneEditorBlockEntity.SLOT_OUTPUT;
                }
                return editor.canPlaceInSlot(slotIndex, stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return 1;
            }
        };
    }

    public int getProgress() {
        return progress;
    }

    public int getMaxTicks() {
        return Math.max(1, maxTicks);
    }

    public int getMode() {
        return mode;
    }

    public int getStructureInvalid() {
        return structureInvalid;
    }

    public boolean isAssembled() {
        return assembled == 1;
    }

    @Override
    public boolean stillValid(Player player) {
        if (editor == null) return true;
        return AbstractContainerMenu.stillValid(access, player, editor.getBlockState().getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot == null || !slot.hasItem()) return result;
        ItemStack raw = slot.getItem();
        result = raw.copy();

        if (slotIndex < GeneEditorBlockEntity.SLOT_COUNT) {
            if (!moveItemStackTo(raw, GeneEditorBlockEntity.SLOT_COUNT, 42, true)) {
                return ItemStack.EMPTY;
            }
        } else if (slotIndex < 33) {
            if (!moveItemStackTo(raw, 0, GeneEditorBlockEntity.SLOT_COUNT, false)
                    && !moveItemStackTo(raw, 33, 42, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!moveItemStackTo(raw, 0, GeneEditorBlockEntity.SLOT_COUNT, false)
                    && !moveItemStackTo(raw, GeneEditorBlockEntity.SLOT_COUNT, 33, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (raw.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return result;
    }
}
