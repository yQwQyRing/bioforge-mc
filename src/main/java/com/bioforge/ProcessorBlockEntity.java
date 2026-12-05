package com.bioforge;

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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 阶段0/1 通用加工方块实体：单输入 + 可选试剂槽 + 产物槽 + 副产物槽。
 * 污染值跟随物品上的 CONTAMINATION 组件，灭菌锅清零，摇床按试剂污染值判定批次报废。
 * 同时作为 Container / MenuProvider 向 GUI 暴露四个槽位。
 */
public class ProcessorBlockEntity extends BlockEntity implements Container, MenuProvider {
    private enum Kind { NONE, FERMENT, MICROSCOPE, AUTOCLAVE, SHAKER, CENTRIFUGE, PCR }

    public static final int SLOT_INPUT = 0;
    public static final int SLOT_REAGENT = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int SLOT_BYPRODUCT = 3;
    public static final int SLOT_COUNT = 4;

    public ItemStack input = ItemStack.EMPTY;
    public ItemStack reagent = ItemStack.EMPTY;
    public ItemStack output = ItemStack.EMPTY;
    public ItemStack byproduct = ItemStack.EMPTY;
    public int progress = 0;

    public ProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(BioForgeMod.PROCESSOR_BE.get(), pos, state);
    }

    private Kind kind() {
        Block block = getBlockState().getBlock();
        if (block == BioForgeMod.FERMENTATION_BARREL.get()) return Kind.FERMENT;
        if (block == BioForgeMod.MICROSCOPE_WORKBENCH.get()) return Kind.MICROSCOPE;
        if (block == BioForgeMod.AUTOCLAVE.get()) return Kind.AUTOCLAVE;
        if (block == BioForgeMod.SHAKER_INCUBATOR.get()) return Kind.SHAKER;
        if (block == BioForgeMod.CENTRIFUGE.get()) return Kind.CENTRIFUGE;
        if (block == BioForgeMod.PCR_THERMAL_CYCLER.get()) return Kind.PCR;
        return Kind.NONE;
    }

    private static String id(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key.toString();
    }

    private static boolean is(ItemStack stack, net.minecraft.world.level.ItemLike item) {
        return stack.is(item.asItem());
    }

    public boolean hasOutput() {
        return !output.isEmpty() || !byproduct.isEmpty();
    }

    /** 返回 true 表示从玩家手中拿走了一个物品。 */
    public boolean accept(ItemStack held) {
        if (held.isEmpty() || hasOutput()) return false;
        if (canPlaceInSlot(SLOT_INPUT, held)) {
            takeOne(held, true);
            return true;
        }
        if (canPlaceInSlot(SLOT_REAGENT, held)) {
            takeOne(held, false);
            return true;
        }
        return false;
    }

    /** GUI 的原料/试剂槽使用同一套判定规则，避免快捷投料与界面投料行为不一致。 */
    public boolean canPlaceInSlot(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot == SLOT_INPUT) return canPlaceInput(stack);
        if (slot == SLOT_REAGENT) return canPlaceReagent(stack);
        return false;
    }

    private boolean canPlaceInput(ItemStack stack) {
        if (!input.isEmpty()) return false;
        switch (kind()) {
            case FERMENT:
                return is(stack, BioForgeMod.FERMENT_MIX) || is(stack, BioForgeMod.SAMPLE_MICROBE)
                        || is(stack, BioForgeMod.STRAIN_STABLE);
            case MICROSCOPE:
                return is(stack, BioForgeMod.SAMPLE_MICROBE);
            case AUTOCLAVE:
                return stack.getOrDefault(ModDataComponents.CONTAMINATION.get(), 0) > 0;
            case SHAKER:
                return is(stack, BioForgeMod.CULTURE_MEDIUM);
            case CENTRIFUGE:
                return is(stack, BioForgeMod.CULTURE);
            case PCR:
                return id(stack).startsWith("bioforge:gene_") || is(stack, BioForgeMod.CRUDE_PRODUCT);
            default:
                return false;
        }
    }

    private boolean canPlaceReagent(ItemStack stack) {
        if (kind() != Kind.SHAKER || !reagent.isEmpty()) return false;
        return is(stack, BioForgeMod.IDENTIFIED_SAMPLE);
    }

    private void takeOne(ItemStack held, boolean toInput) {
        ItemStack one = held.copy();
        one.setCount(1);
        if (toInput) {
            input = one;
        } else {
            reagent = one;
        }
        held.shrink(1);
        progress = 0;
        setChanged();
    }

    private boolean canProcess() {
        if (input.isEmpty() || !output.isEmpty()) return false;
        if (kind() == Kind.SHAKER && reagent.isEmpty()) return false;
        return ticks() > 0;
    }

    private int ticks() {
        switch (kind()) {
            case FERMENT: return 200;
            case MICROSCOPE: return 100;
            case AUTOCLAVE: return 120;
            case SHAKER: return 300;
            case CENTRIFUGE: return 200;
            case PCR: return 150;
            default: return 0;
        }
    }

    /** 菜单额外数据需要知道当前机器处理时长，用于绘制进度条。 */
    public int processingTicks() {
        return ticks();
    }

    public static void tick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, ProcessorBlockEntity be) {
        if (!be.canProcess()) return;
        be.progress++;
        if (be.progress >= be.ticks()) {
            be.finish();
            be.progress = 0;
            be.setChanged();
        }
    }

    private void finish() {
        switch (kind()) {
            case FERMENT:
                if (is(input, BioForgeMod.STRAIN_STABLE)) {
                    output = new ItemStack(BioForgeMod.METABOLITE.get(), 2);
                } else if (is(input, BioForgeMod.FERMENT_MIX)) {
                    output = new ItemStack(BioForgeMod.ETHANOL.get());
                } else {
                    output = new ItemStack(BioForgeMod.LACTIC_ACID.get());
                }
                byproduct = new ItemStack(BioForgeMod.SPENT_BROTH.get());
                input = ItemStack.EMPTY;
                break;
            case MICROSCOPE: {
                int identifiedContam = input.getOrDefault(ModDataComponents.CONTAMINATION.get(), 0);
                ItemStack identified = new ItemStack(BioForgeMod.IDENTIFIED_SAMPLE.get());
                identified.set(ModDataComponents.CONTAMINATION.get(), identifiedContam);
                output = identified;
                input = ItemStack.EMPTY;
                break;
            }
            case AUTOCLAVE:
                output = input.copy();
                output.setCount(1);
                output.set(ModDataComponents.CONTAMINATION.get(), 0);
                input = ItemStack.EMPTY;
                break;
            case SHAKER:
                int contamination = reagent.getOrDefault(ModDataComponents.CONTAMINATION.get(), 0)
                        + level.getRandom().nextInt(21);
                if (contamination > 50) {
                    output = new ItemStack(BioForgeMod.SPOILED_BATCH.get());
                } else {
                    output = new ItemStack(BioForgeMod.CULTURE.get());
                    output.set(ModDataComponents.CONTAMINATION.get(), contamination);
                }
                input = ItemStack.EMPTY;
                reagent = ItemStack.EMPTY;
                break;
            case CENTRIFUGE:
                output = new ItemStack(BioForgeMod.CRUDE_PRODUCT.get());
                byproduct = new ItemStack(BioForgeMod.SPENT_BROTH.get());
                input = ItemStack.EMPTY;
                break;
            case PCR:
                if (is(input, BioForgeMod.CRUDE_PRODUCT)) {
                    // 质粒提取：粗产物 → 两份空质粒（不再走工作台配方）。
                    output = new ItemStack(BioForgeMod.PLASMID_EMPTY.get(), 2);
                } else {
                    output = input.copy();
                    output.setCount(2);
                }
                input = ItemStack.EMPTY;
                break;
            default:
                break;
        }
        setChanged();
    }

    public void collect(Player player) {
        if (!output.isEmpty()) {
            give(player, output);
            output = ItemStack.EMPTY;
        }
        if (!byproduct.isEmpty()) {
            give(player, byproduct);
            byproduct = ItemStack.EMPTY;
        }
        setChanged();
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    // ---------- Container：供 GUI 槽位读写 ----------

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        return input.isEmpty() && reagent.isEmpty() && output.isEmpty() && byproduct.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        switch (slot) {
            case SLOT_INPUT: return input;
            case SLOT_REAGENT: return reagent;
            case SLOT_OUTPUT: return output;
            case SLOT_BYPRODUCT: return byproduct;
            default: return ItemStack.EMPTY;
        }
    }

    private void setSlot(int slot, ItemStack stack) {
        ItemStack value = stack == null ? ItemStack.EMPTY : stack;
        switch (slot) {
            case SLOT_INPUT: input = value; break;
            case SLOT_REAGENT: reagent = value; break;
            case SLOT_OUTPUT: output = value; break;
            case SLOT_BYPRODUCT: byproduct = value; break;
            default: return;
        }
        if (slot == SLOT_INPUT || slot == SLOT_REAGENT) {
            progress = 0;
        }
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        setSlot(slot, stack);
        setChanged();
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack current = getItem(slot);
        if (current.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        int take = Math.min(amount, current.getCount());
        ItemStack result = current.copy();
        result.setCount(take);
        current.shrink(take);
        if (current.isEmpty()) {
            setSlot(slot, ItemStack.EMPTY);
        }
        setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack current = getItem(slot);
        if (current.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = current.copy();
        setSlot(slot, ItemStack.EMPTY);
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        input = ItemStack.EMPTY;
        reagent = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
        byproduct = ItemStack.EMPTY;
        progress = 0;
        setChanged();
    }

    // ---------- MenuProvider ----------

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ProcessorMenu(containerId, playerInventory, this, getBlockPos(), processingTicks());
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    // ---------- 持久化 ----------

    private static void saveStack(CompoundTag tag, String key, ItemStack stack) {
        if (stack.isEmpty()) return;
        CompoundTag entry = new CompoundTag();
        entry.putString("Id", id(stack));
        entry.putInt("Count", stack.getCount());
        entry.putInt("Contamination", stack.getOrDefault(ModDataComponents.CONTAMINATION.get(), 0));
        tag.put(key, entry);
    }

    private static ItemStack loadStack(CompoundTag tag, String key) {
        if (!tag.contains(key)) return ItemStack.EMPTY;
        CompoundTag entry = tag.getCompound(key);
        ResourceLocation rl = ResourceLocation.tryParse(entry.getString("Id"));
        if (rl == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.get(rl);
        ItemStack stack = new ItemStack(item, Math.max(1, entry.getInt("Count")));
        if (entry.contains("Contamination")) {
            stack.set(ModDataComponents.CONTAMINATION.get(), entry.getInt("Contamination"));
        }
        return stack;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveStack(tag, "Input", input);
        saveStack(tag, "Reagent", reagent);
        saveStack(tag, "Output", output);
        saveStack(tag, "Byproduct", byproduct);
        tag.putInt("Progress", progress);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        input = loadStack(tag, "Input");
        reagent = loadStack(tag, "Reagent");
        output = loadStack(tag, "Output");
        byproduct = loadStack(tag, "Byproduct");
        progress = tag.getInt("Progress");
    }
}
