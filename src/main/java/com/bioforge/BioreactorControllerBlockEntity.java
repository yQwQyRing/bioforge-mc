package com.bioforge;

import java.util.Arrays;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 阶段3 生物发酵控制器：必须紧贴发酵罐组才能工作。
 *
 * <p>右击打开 GUI：装入搅拌片解锁发酵，放入培养液（培养基/营养液）与菌种后启动。
 * 发酵按罐组规模放大：罐越多容量越大、单批消耗与产出越多、耗时也越长。
 * 培养液实际存储在连通的发酵罐里，控制器只持有槽位与发酵进度。
 */
public class BioreactorControllerBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int SLOT_BROTH = 0;
    public static final int SLOT_BLADE = 1;
    public static final int SLOT_STRAIN = 2;
    public static final int SLOT_OUTPUT = 3;
    public static final int SLOT_COUNT = 4;

    public final ItemStack[] slots = new ItemStack[SLOT_COUNT];
    public int progress = 0;
    public boolean running = false;
    /** 最近操作者：用于把专注度接入发酵成功率与污染判定。 */
    private java.util.UUID lastOperator = null;

    public BioreactorControllerBlockEntity(BlockPos pos, BlockState state) {
        super(BioForgeMod.BIOREACTOR_CONTROLLER_BE.get(), pos, state);
        Arrays.fill(slots, ItemStack.EMPTY);
    }

    // ---------- 罐组视角 ----------

    private List<FermentationTankBlockEntity> tanks() {
        return level == null ? List.of() : FermentationTankBlock.connectedTanks(level, getBlockPos());
    }

    public int tankCount() {
        return tanks().size();
    }

    public int capacityMb() {
        return FermentationClusterRules.capacity(tankCount());
    }

    public int brothMb() {
        int total = 0;
        for (FermentationTankBlockEntity tank : tanks()) total += tank.brothMb;
        return total;
    }

    public boolean hasBlade() {
        ItemStack blade = slots[SLOT_BLADE];
        return !blade.isEmpty()
                && FermentationClusterRules.isAgitatorBlade(id(blade));
    }

    public boolean hasStrain() {
        ItemStack strain = slots[SLOT_STRAIN];
        return !strain.isEmpty() && FermentationClusterRules.isStrain(id(strain));
    }

    public int maxTicks() {
        return FermentationClusterRules.batchTicks(Math.max(1, tankCount()));
    }

    public boolean canStart() {
        return FermentationClusterRules.canStart(hasBlade(), tankCount(), brothMb(),
                hasStrain(), slots[SLOT_OUTPUT].isEmpty());
    }

    /** GUI 上的启动/停止按钮：服务端校验条件后切换运行状态。 */
    public void toggleRunning(Player player) {
        if (level == null || level.isClientSide()) return;
        if (running) {
            running = false;
            progress = 0;
            if (player != null) {
                player.sendSystemMessage(Component.translatable("message.bioforge.bioreactor.stopped"));
            }
        } else {
            if (tankCount() == 0) {
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("message.bioforge.bioreactor.no_tank"));
                }
                return;
            }
            if (!hasBlade()) {
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("message.bioforge.bioreactor.no_blade"));
                }
                return;
            }
            if (!hasStrain()) {
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("message.bioforge.bioreactor.no_strain"));
                }
                return;
            }
            if (brothMb() < FermentationClusterRules.brothNeeded(tankCount())) {
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("message.bioforge.bioreactor.no_broth"));
                }
                return;
            }
            if (!slots[SLOT_OUTPUT].isEmpty()) {
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("message.bioforge.bioreactor.output_full"));
                }
                return;
            }
            running = true;
            progress = 0;
            if (player != null) {
                lastOperator = player.getUUID();
                player.sendSystemMessage(Component.translatable("message.bioforge.bioreactor.started"));
            }
        }
        setChanged();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BioreactorControllerBlockEntity be) {
        if (level.isClientSide()) return;
        // 培养液槽的物品会持续转成 mB 注入罐组，直到罐组满或无料。
        be.injectBroth();
        if (!be.running) return;
        if (!be.canStart()) {
            be.running = false;
            be.progress = 0;
            be.setChanged();
            return;
        }
        be.progress++;
        if (be.progress >= be.maxTicks()) {
            be.finish();
            be.progress = 0;
            be.running = false;
            be.setChanged();
        }
    }

    /** 把培养液槽里的物项逐个转成 mB 注入罐组，直到装满或无料。 */
    private void injectBroth() {
        ItemStack stack = slots[SLOT_BROTH];
        if (stack.isEmpty()) return;
        int perItem = FermentationClusterRules.mbFromItem(id(stack));
        if (perItem <= 0) return;
        List<FermentationTankBlockEntity> tanks = tanks();
        if (tanks.isEmpty()) return;
        int capacity = FermentationClusterRules.capacity(tanks.size());
        int current = tanks.stream().mapToInt(tank -> tank.brothMb).sum();
        int room = capacity - current;
        int injectable = Math.min(room / perItem, stack.getCount());
        if (injectable <= 0) return;
        int totalAdd = injectable * perItem;
        int[] shares = FermentationClusterRules.distribute(totalAdd, tanks.size());
        for (int i = 0; i < tanks.size(); i++) {
            tanks.get(i).addBroth(shares[i]);
        }
        stack.shrink(injectable);
        setChanged();
    }

    private void finish() {
        List<FermentationTankBlockEntity> tanks = tanks();
        int tankCount = tanks.size();
        int needed = FermentationClusterRules.brothNeeded(tankCount);
        int[] shares = FermentationClusterRules.distribute(needed, tankCount);
        for (int i = 0; i < tanks.size(); i++) {
            tanks.get(i).drainBroth(shares[i]);
        }

        int contamination = slots[SLOT_STRAIN]
                .getOrDefault(ModDataComponents.CONTAMINATION.get(), 0);
        int success = 100;
        if (lastOperator != null && level != null) {
            Player operator = level.getPlayerByUUID(lastOperator);
            if (operator != null) {
                success = ConstitutionEffects.successChance(operator, 100);
            }
        }
        boolean spoiled = FermentationClusterRules.spoiled(contamination)
                || level != null && level.getRandom().nextInt(100) >= success;

        String productId = spoiled
                ? "bioforge:spoiled_batch"
                : FermentationClusterRules.strainProduct(id(slots[SLOT_STRAIN]));
        if (productId == null) productId = "bioforge:spoiled_batch";
        ItemStack product = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(productId)),
                FermentationClusterRules.batchYield(tankCount));
        slots[SLOT_OUTPUT] = product;
        slots[SLOT_STRAIN].shrink(1);
        setChanged();
    }

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    // ---------- 槽位规则 ----------

    public boolean canPlaceInSlot(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        return switch (slot) {
            case SLOT_BROTH -> !slots[SLOT_BROTH].isEmpty()
                    ? false
                    : FermentationClusterRules.mbFromItem(id(stack)) > 0;
            case SLOT_BLADE -> !slots[SLOT_BLADE].isEmpty()
                    ? false
                    : FermentationClusterRules.isAgitatorBlade(id(stack));
            case SLOT_STRAIN -> !slots[SLOT_STRAIN].isEmpty()
                    ? false
                    : FermentationClusterRules.isStrain(id(stack));
            default -> false;
        };
    }

    /** 发酵进行中不允许取走核心配件，避免运行条件在半途失效。 */
    public boolean canTakeFromSlot(int slot) {
        if (!running) return true;
        return slot == SLOT_OUTPUT;
    }

    // ---------- Container ----------

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : slots) if (!stack.isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < SLOT_COUNT ? slots[slot] : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SLOT_COUNT) return;
        slots[slot] = stack == null ? ItemStack.EMPTY : stack;
        if (slot != SLOT_OUTPUT) {
            progress = 0;
            running = false;
        }
        setChanged();
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack current = getItem(slot);
        if (current.isEmpty() || amount <= 0 || !canTakeFromSlot(slot)) return ItemStack.EMPTY;
        int take = Math.min(amount, current.getCount());
        ItemStack result = current.copy();
        result.setCount(take);
        current.shrink(take);
        if (current.isEmpty()) setItem(slot, ItemStack.EMPTY);
        setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack current = getItem(slot);
        if (current.isEmpty() || !canTakeFromSlot(slot)) return ItemStack.EMPTY;
        ItemStack result = current.copy();
        setItem(slot, ItemStack.EMPTY);
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        Arrays.fill(slots, ItemStack.EMPTY);
        progress = 0;
        running = false;
        setChanged();
    }

    // ---------- MenuProvider ----------

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        lastOperator = player.getUUID();
        return new BioreactorMenu(containerId, playerInventory, this);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    // ---------- 持久化 ----------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!slots[i].isEmpty()) tag.put("Slot" + i, slots[i].save(registries));
        }
        tag.putInt("Progress", progress);
        tag.putBoolean("Running", running);
        if (lastOperator != null) tag.putUUID("Operator", lastOperator);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots[i] = tag.contains("Slot" + i)
                    ? ItemStack.parseOptional(registries, tag.getCompound("Slot" + i))
                    : ItemStack.EMPTY;
        }
        progress = tag.getInt("Progress");
        running = tag.getBoolean("Running");
        lastOperator = tag.hasUUID("Operator") ? tag.getUUID("Operator") : null;
    }
}
