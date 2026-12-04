package com.bioforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 阶段0/1 通用加工方块实体：单输入 + 可选试剂槽 + 产物槽 + 副产物槽。
 * 污染值跟随物品上的 CONTAMINATION 组件，灭菌锅清零，摇床按试剂污染值判定批次报废。
 */
public class ProcessorBlockEntity extends BlockEntity {
    private enum Kind { NONE, FERMENT, MICROSCOPE, AUTOCLAVE, SHAKER, CENTRIFUGE, PCR }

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
        switch (kind()) {
            case FERMENT:
                if (input.isEmpty() && (is(held, BioForgeMod.FERMENT_MIX) || is(held, BioForgeMod.SAMPLE_MICROBE))) {
                    takeOne(held, true);
                    return true;
                }
                return false;
            case MICROSCOPE:
                if (input.isEmpty() && is(held, BioForgeMod.SAMPLE_MICROBE)) {
                    takeOne(held, true);
                    return true;
                }
                return false;
            case AUTOCLAVE:
                if (input.isEmpty() && held.getOrDefault(ModDataComponents.CONTAMINATION.get(), 0) > 0) {
                    takeOne(held, true);
                    return true;
                }
                return false;
            case SHAKER:
                if (input.isEmpty() && is(held, BioForgeMod.CULTURE_MEDIUM)) {
                    takeOne(held, true);
                    return true;
                }
                if (reagent.isEmpty() && is(held, BioForgeMod.IDENTIFIED_SAMPLE)) {
                    takeOne(held, true);
                    return true;
                }
                return false;
            case CENTRIFUGE:
                if (input.isEmpty() && is(held, BioForgeMod.CULTURE)) {
                    takeOne(held, true);
                    return true;
                }
                return false;
            case PCR:
                if (input.isEmpty() && id(held).startsWith("bioforge:gene_")) {
                    takeOne(held, true);
                    return true;
                }
                return false;
            default:
                return false;
        }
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

    /** 摇床的试剂走 reagent 槽，其余机器试剂槽恒空。 */
    public boolean acceptReagent(ItemStack held) {
        return kind() == Kind.SHAKER && accept(held);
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
                if (is(input, BioForgeMod.FERMENT_MIX)) {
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
                output = input.copy();
                output.setCount(2);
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
