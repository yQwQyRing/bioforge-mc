package com.bioforge;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 基因提取器：组织样本 → 按生物来源选择基因片段。 */
public class GeneExtractorBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int SLOT_COUNT = 2;

    public ItemStack input = ItemStack.EMPTY;
    public ItemStack output = ItemStack.EMPTY;

    public GeneExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(BioForgeMod.GENE_EXTRACTOR_BE.get(), pos, state);
    }

    public boolean hasOutput() {
        return !output.isEmpty();
    }

    /** 组织样本上的来源 ID；没有标签时为空字符串。 */
    public String source() {
        if (!input.is(BioForgeMod.TISSUE_SAMPLE.get())) return "";
        return input.getOrDefault(ModDataComponents.GENE_SOURCE.get(), "");
    }

    public List<String> options() {
        return GeneTraitRules.options(source());
    }

    /** 由 GUI 按钮触发；按钮编号对应 options() 的索引。 */
    public boolean extract(int buttonId) {
        String source = source();
        List<String> options = options();
        if (source.isEmpty() || !output.isEmpty() || buttonId < 0 || buttonId >= options.size()) {
            return false;
        }
        String trait = options.get(buttonId);
        ItemStack result = new ItemStack(BioForgeMod.GENE_FRAGMENT.get());
        result.set(ModDataComponents.GENE_TRAIT.get(), trait);
        result.set(ModDataComponents.GENE_SOURCE.get(), source);
        output = result;
        input = ItemStack.EMPTY;
        setChanged();
        return true;
    }

    public void collect(Player player) {
        if (output.isEmpty()) return;
        if (!player.getInventory().add(output)) {
            player.drop(output, false);
        }
        output = ItemStack.EMPTY;
        setChanged();
    }

    // ---------- Container ----------

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        return input.isEmpty() && output.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        if (slot == SLOT_INPUT) return input;
        if (slot == SLOT_OUTPUT) return output;
        return ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        ItemStack value = stack == null ? ItemStack.EMPTY : stack;
        if (slot == SLOT_INPUT) input = value;
        else if (slot == SLOT_OUTPUT) output = value;
        else return;
        setChanged();
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack current = getItem(slot);
        if (current.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        ItemStack result = current.copy();
        result.setCount(Math.min(amount, current.getCount()));
        current.shrink(result.getCount());
        if (current.isEmpty()) setItem(slot, ItemStack.EMPTY);
        setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack current = getItem(slot);
        if (current.isEmpty()) return ItemStack.EMPTY;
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
        input = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
        setChanged();
    }

    // ---------- MenuProvider ----------

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new GeneExtractorMenu(containerId, playerInventory, this);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    // ---------- 持久化 ----------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!input.isEmpty()) tag.put("Input", input.save(registries));
        if (!output.isEmpty()) tag.put("Output", output.save(registries));
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        input = tag.contains("Input")
                ? ItemStack.parseOptional(registries, tag.getCompound("Input")) : ItemStack.EMPTY;
        output = tag.contains("Output")
                ? ItemStack.parseOptional(registries, tag.getCompound("Output")) : ItemStack.EMPTY;
    }
}
