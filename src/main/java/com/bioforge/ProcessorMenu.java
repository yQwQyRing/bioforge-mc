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
 * 六台加工机器共用的菜单：4 个机器槽 + 27 个背包槽 + 9 个快捷栏槽。
 * 客户端构造只接收坐标与处理时长，物品与进度由同步包填充。
 */
public class ProcessorMenu extends AbstractContainerMenu {
    private final ProcessorBlockEntity machine;
    private final ContainerLevelAccess access;
    private final int maxTicks;
    private int progress = 0;

    public ProcessorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, null, extraData.readBlockPos(), extraData.readInt());
    }

    public ProcessorMenu(int containerId, Inventory playerInventory, ProcessorBlockEntity machine,
                         BlockPos pos, int maxTicks) {
        super(BioForgeMod.PROCESSOR_MENU.get(), containerId);
        this.machine = machine;
        this.maxTicks = Math.max(1, maxTicks);
        this.access = machine == null
                ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(machine.getLevel(), machine.getBlockPos());

        Container container = machine == null ? new SimpleContainer(ProcessorBlockEntity.SLOT_COUNT) : machine;

        addSlot(new Slot(container, ProcessorBlockEntity.SLOT_INPUT, 44, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ProcessorMenu.this.canPlace(ProcessorBlockEntity.SLOT_INPUT, stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return 1;
            }
        });
        addSlot(new Slot(container, ProcessorBlockEntity.SLOT_REAGENT, 80, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ProcessorMenu.this.canPlace(ProcessorBlockEntity.SLOT_REAGENT, stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return 1;
            }
        });
        addSlot(new Slot(container, ProcessorBlockEntity.SLOT_OUTPUT, 116, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addSlot(new Slot(container, ProcessorBlockEntity.SLOT_BYPRODUCT, 116, 70) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return machine == null ? progress : machine.progress;
            }

            @Override
            public void set(int value) {
                progress = value;
                if (machine != null) {
                    machine.progress = value;
                }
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

    private boolean canPlace(int slot, ItemStack stack) {
        if (machine == null) {
            return slot == ProcessorBlockEntity.SLOT_INPUT || slot == ProcessorBlockEntity.SLOT_REAGENT;
        }
        return machine.canPlaceInSlot(slot, stack);
    }

    public int getProgress() {
        return progress;
    }

    public int getMaxTicks() {
        return maxTicks;
    }

    @Override
    public boolean stillValid(Player player) {
        if (machine == null) {
            return true;
        }
        return AbstractContainerMenu.stillValid(access, player, machine.getBlockState().getBlock());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot == null || !slot.hasItem()) {
            return result;
        }
        ItemStack raw = slot.getItem();
        result = raw.copy();

        if (slotIndex < ProcessorBlockEntity.SLOT_COUNT) {
            if (!moveItemStackTo(raw, ProcessorBlockEntity.SLOT_COUNT, 40, true)) {
                return ItemStack.EMPTY;
            }
        } else if (slotIndex < 31) {
            if (!moveItemStackTo(raw, 0, ProcessorBlockEntity.SLOT_COUNT, false)
                    && !moveItemStackTo(raw, 31, 40, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!moveItemStackTo(raw, 0, ProcessorBlockEntity.SLOT_COUNT, false)
                    && !moveItemStackTo(raw, ProcessorBlockEntity.SLOT_COUNT, 31, false)) {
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
