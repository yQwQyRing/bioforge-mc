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

/** 发酵控制器菜单：培养液 / 搅拌片 / 菌种 / 产物四槽 + 玩家背包。 */
public class BioreactorMenu extends AbstractContainerMenu {
    private static final int MACHINE_END = BioreactorControllerBlockEntity.SLOT_COUNT;
    private static final int MAIN_END = MACHINE_END + 27;
    private static final int HOTBAR_END = MAIN_END + 9;

    private final BioreactorControllerBlockEntity controller;
    private final ContainerLevelAccess access;
    /** 客户端菜单没有方块实体，但按钮需要真实坐标发往服务端，故单独保存。 */
    private final BlockPos controllerPos;
    private int progress = 0;
    private int maxTicks = 1;
    private int tankCount = 0;
    private int brothMb = 0;
    private int capacityMb = 0;
    private int running = 0;
    private int canStart = 0;

    public BioreactorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, null, extraData.readBlockPos());
    }

    public BioreactorMenu(int containerId, Inventory playerInventory, BioreactorControllerBlockEntity controller) {
        this(containerId, playerInventory, controller, controller.getBlockPos());
    }

    private BioreactorMenu(int containerId, Inventory playerInventory,
                           BioreactorControllerBlockEntity controller, BlockPos pos) {
        super(BioForgeMod.BIOREACTOR_MENU.get(), containerId);
        this.controller = controller;
        this.controllerPos = pos;
        this.access = controller == null
                ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(controller.getLevel(), pos);

        Container container = controller == null
                ? new SimpleContainer(BioreactorControllerBlockEntity.SLOT_COUNT)
                : controller;

        addSlot(machineSlot(container, BioreactorControllerBlockEntity.SLOT_BROTH, 26, 34));
        addSlot(machineSlot(container, BioreactorControllerBlockEntity.SLOT_BLADE, 62, 34));
        addSlot(machineSlot(container, BioreactorControllerBlockEntity.SLOT_STRAIN, 98, 34));
        addSlot(new Slot(container, BioreactorControllerBlockEntity.SLOT_OUTPUT, 140, 54) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public int getMaxStackSize() {
                return 64;
            }
        });

        addDataSlot(sync(DataSlotKind.PROGRESS));
        addDataSlot(sync(DataSlotKind.MAX_TICKS));
        addDataSlot(sync(DataSlotKind.TANK_COUNT));
        addDataSlot(sync(DataSlotKind.BROTH_MB));
        addDataSlot(sync(DataSlotKind.CAPACITY_MB));
        addDataSlot(sync(DataSlotKind.RUNNING));
        addDataSlot(sync(DataSlotKind.CAN_START));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 92 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 150));
        }
    }

    private enum DataSlotKind { PROGRESS, MAX_TICKS, TANK_COUNT, BROTH_MB, CAPACITY_MB, RUNNING, CAN_START }

    private DataSlot sync(DataSlotKind kind) {
        return new DataSlot() {
            @Override
            public int get() {
                if (controller == null) return defaultValue(kind);
                return switch (kind) {
                    case PROGRESS -> controller.progress;
                    case MAX_TICKS -> controller.maxTicks();
                    case TANK_COUNT -> controller.tankCount();
                    case BROTH_MB -> controller.brothMb();
                    case CAPACITY_MB -> controller.capacityMb();
                    case RUNNING -> controller.running ? 1 : 0;
                    case CAN_START -> controller.canStart() ? 1 : 0;
                };
            }

            @Override
            public void set(int value) {
                switch (kind) {
                    case PROGRESS -> progress = value;
                    case MAX_TICKS -> maxTicks = value;
                    case TANK_COUNT -> tankCount = value;
                    case BROTH_MB -> brothMb = value;
                    case CAPACITY_MB -> capacityMb = value;
                    case RUNNING -> running = value;
                    case CAN_START -> canStart = value;
                }
            }
        };
    }

    private static int defaultValue(DataSlotKind kind) {
        return switch (kind) {
            case MAX_TICKS -> 1;
            default -> 0;
        };
    }

    private Slot machineSlot(Container container, int slotIndex, int x, int y) {
        return new Slot(container, slotIndex, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                if (controller == null) return slotIndex != BioreactorControllerBlockEntity.SLOT_OUTPUT;
                return controller.canPlaceInSlot(slotIndex, stack);
            }

            @Override
            public boolean mayPickup(Player player) {
                return controller == null || controller.canTakeFromSlot(slotIndex);
            }

            @Override
            public int getMaxStackSize() {
                return 64;
            }
        };
    }

    public int getProgress() {
        return progress;
    }

    public int getMaxTicks() {
        return Math.max(1, maxTicks);
    }

    public int getTankCount() {
        return tankCount;
    }

    public int getBrothMb() {
        return brothMb;
    }

    public int getCapacityMb() {
        return capacityMb;
    }

    public boolean isRunning() {
        return running != 0;
    }

    public boolean canStart() {
        return canStart != 0;
    }

    public BlockPos getControllerPos() {
        return controllerPos;
    }

    @Override
    public boolean stillValid(Player player) {
        if (controller == null) return true;
        return AbstractContainerMenu.stillValid(access, player,
                BioForgeMod.BIOREACTOR_CONTROLLER.get());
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
        if (raw.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return result;
    }
}
