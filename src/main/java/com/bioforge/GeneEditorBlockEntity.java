package com.bioforge;

import java.util.ArrayList;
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

/**
 * 阶段2 单方块基因编辑器（质粒构建仪）。
 *
 * <p>不再需要冷链环绕、多方块图纸或工程师锤：右键方块打开 GUI，
 * 放入空质粒后显示 3 个基因插槽，插满第 3 个解锁第 4 个，插满第 4 个解锁第 5 个。
 * 最后放入缓冲液和限制酶，即可合成携带组合性状的重组质粒。
 *
 * <p>工作模式由主输入槽物品自动判定：
 * <ul>
 *   <li>空质粒 → 重组：1~5 个基因片段 + 缓冲液 + 限制酶 → 重组质粒</li>
 *   <li>重组质粒 → 转化：细胞培养物 → 工程菌株或失败培养物</li>
 *   <li>工程菌株 → 筛选：稳定菌株并提升表达强度</li>
 * </ul>
 */
public class GeneEditorBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int MODE_NONE = 0;
    public static final int MODE_RECOMBINE = 1;
    public static final int MODE_TRANSFORM = 2;
    public static final int MODE_SELECT = 3;

    public static final int SLOT_PRIMARY = 0;
    public static final int SLOT_GENE1 = 1;
    public static final int SLOT_GENE2 = 2;
    public static final int SLOT_GENE3 = 3;
    public static final int SLOT_GENE4 = 4;
    public static final int SLOT_GENE5 = 5;
    public static final int SLOT_BUFFER = 6;
    public static final int SLOT_ENZYME = 7;
    public static final int SLOT_OUTPUT = 8;
    public static final int SLOT_COUNT = 9;

    public final ItemStack[] slots = new ItemStack[SLOT_COUNT];
    public int progress = 0;
    /** 最近操作者：用于把专注度接入转化成功率；未记录时按 0 计算。 */
    private java.util.UUID lastOperator = null;

    public GeneEditorBlockEntity(BlockPos pos, BlockState state) {
        super(BioForgeMod.GENE_EDITOR_BE.get(), pos, state);
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots[i] = ItemStack.EMPTY;
        }
    }

    // ---------- 模式与插槽 ----------

    /** 根据主输入槽物品自动判定工作模式。 */
    public int mode() {
        ItemStack primary = slots[SLOT_PRIMARY];
        if (primary.isEmpty()) return MODE_NONE;
        if (primary.is(BioForgeMod.PLASMID_EMPTY.get())) return MODE_RECOMBINE;
        if (primary.is(BioForgeMod.RECOMBINANT_PLASMID.get())) return MODE_TRANSFORM;
        if (primary.is(BioForgeMod.STRAIN_ENGINEERED.get())) return MODE_SELECT;
        return MODE_NONE;
    }

    /** 已放入的基因片段数量（按槽位计，重复性状也占槽）。 */
    public int filledGeneCount() {
        int count = 0;
        for (int i = SLOT_GENE1; i <= SLOT_GENE5; i++) {
            if (!slots[i].isEmpty()) count++;
        }
        return count;
    }

    /** 当前可见基因插槽数；未放入质粒时为 0，重组模式下为 3~5。 */
    public int visibleGeneSlots() {
        return mode() == MODE_RECOMBINE
                ? GeneEditorLayout.visibleGeneSlots(filledGeneCount())
                : 0;
    }

    public int processingTicks() {
        switch (mode()) {
            case MODE_RECOMBINE: return 200;
            case MODE_TRANSFORM: return 240;
            case MODE_SELECT: return 180;
            default: return 0;
        }
    }

    public boolean hasOutput() {
        return !slots[SLOT_OUTPUT].isEmpty();
    }

    /** GUI 槽位放行规则；具体匹配在 canProcess 中判定。 */
    public boolean canPlaceInSlot(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        switch (slot) {
            case SLOT_PRIMARY:
                return stack.is(BioForgeMod.PLASMID_EMPTY.get())
                        || stack.is(BioForgeMod.RECOMBINANT_PLASMID.get())
                        || stack.is(BioForgeMod.STRAIN_ENGINEERED.get());
            case SLOT_GENE1:
            case SLOT_GENE2:
            case SLOT_GENE3:
            case SLOT_GENE4:
            case SLOT_GENE5:
                return mode() == MODE_RECOMBINE
                        && slot < SLOT_GENE1 + visibleGeneSlots()
                        && geneTrait(stack) != null;
            case SLOT_BUFFER:
                return (mode() == MODE_RECOMBINE && stack.is(BioForgeMod.BUFFER_SOLUTION.get()))
                        || (mode() == MODE_TRANSFORM && stack.is(BioForgeMod.CULTURE.get()));
            case SLOT_ENZYME:
                return mode() == MODE_RECOMBINE && stack.is(BioForgeMod.RESTRICTION_ENZYME.get());
            default:
                return false;
        }
    }

    /** 锁定中的基因槽不允许取物，避免隐藏槽位的误操作。 */
    public boolean canTakeFromSlot(int slot) {
        return slot < SLOT_GENE1 || slot > SLOT_GENE5 || slot < SLOT_GENE1 + visibleGeneSlots();
    }

    private boolean canProcess() {
        if (!slots[SLOT_OUTPUT].isEmpty()) return false;
        int mode = mode();
        if (mode == MODE_NONE || processingTicks() <= 0) return false;
        if (mode == MODE_RECOMBINE) {
            return slots[SLOT_BUFFER].is(BioForgeMod.BUFFER_SOLUTION.get())
                    && slots[SLOT_ENZYME].is(BioForgeMod.RESTRICTION_ENZYME.get())
                    && collectGenes() != null;
        }
        if (mode == MODE_TRANSFORM) {
            return slots[SLOT_BUFFER].is(BioForgeMod.CULTURE.get());
        }
        // MODE_SELECT：只需要工程菌株，试剂槽可空
        return true;
    }

    public static void tick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
                            GeneEditorBlockEntity be) {
        if (!be.canProcess()) return;
        be.progress++;
        if (be.progress >= be.processingTicks()) {
            be.finish();
            be.progress = 0;
            be.setChanged();
        }
    }

    /** 收集 1~5 号槽的基因片段性状，去重后以逗号拼接；无有效基因返回 null。 */
    private String collectGenes() {
        List<String> genes = new ArrayList<>();
        for (int i = SLOT_GENE1; i <= SLOT_GENE5; i++) {
            String trait = geneTrait(slots[i]);
            if (trait != null && !genes.contains(trait)) {
                genes.add(trait);
            }
        }
        return genes.isEmpty() ? null : String.join(",", genes);
    }

    /** 基因片段物品 → 性状 ID。 */
    private static String geneTrait(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(BioForgeMod.GENE_FRAGMENT.get())) {
            String trait = stack.getOrDefault(ModDataComponents.GENE_TRAIT.get(), "");
            return trait.isEmpty() ? null : trait;
        }
        if (stack.is(BioForgeMod.GENE_YIELD.get())) return "yield_up";
        if (stack.is(BioForgeMod.GENE_GLOW.get())) return "bioluminescent";
        if (stack.is(BioForgeMod.GENE_HARDY.get())) return "stress_tolerant";
        return null;
    }

    private static int geneCount(String geneSlots) {
        if (geneSlots == null || geneSlots.isEmpty()) return 0;
        return geneSlots.split(",").length;
    }

    private void finish() {
        int mode = mode();
        ItemStack primary = slots[SLOT_PRIMARY];
        ItemStack result;

        switch (mode) {
            case MODE_RECOMBINE: {
                String genes = collectGenes();
                result = new ItemStack(BioForgeMod.RECOMBINANT_PLASMID.get());
                result.set(ModDataComponents.GENE_SLOTS.get(), genes);
                result.set(ModDataComponents.TRAITS.get(), genes.replace(',', '+'));
                result.set(ModDataComponents.EXPRESSION.get(), 1);
                for (int i = SLOT_GENE1; i <= SLOT_GENE5; i++) {
                    slots[i] = ItemStack.EMPTY;
                }
                slots[SLOT_BUFFER] = ItemStack.EMPTY;
                slots[SLOT_ENZYME] = ItemStack.EMPTY;
                break;
            }
            case MODE_TRANSFORM: {
                String genes = primary.getOrDefault(ModDataComponents.GENE_SLOTS.get(), "");
                int contamination = slots[SLOT_BUFFER]
                        .getOrDefault(ModDataComponents.CONTAMINATION.get(), 0);
                int chance = Math.max(20, 85 - geneCount(genes) * 5 - contamination / 10);
                if (lastOperator != null && level != null) {
                    Player operator = level.getPlayerByUUID(lastOperator);
                    if (operator != null) {
                        chance = ConstitutionEffects.successChance(operator, chance);
                    }
                }
                if (level != null && level.getRandom().nextInt(100) < chance) {
                    result = new ItemStack(BioForgeMod.STRAIN_ENGINEERED.get());
                    result.set(ModDataComponents.GENE_SLOTS.get(), genes);
                    result.set(ModDataComponents.TRAITS.get(), genes.replace(',', '+'));
                    result.set(ModDataComponents.EXPRESSION.get(), 1);
                } else {
                    result = new ItemStack(BioForgeMod.FAILED_CULTURE.get());
                }
                slots[SLOT_BUFFER] = ItemStack.EMPTY;
                break;
            }
            case MODE_SELECT: {
                String genes = primary.getOrDefault(ModDataComponents.GENE_SLOTS.get(), "");
                int expression = primary.getOrDefault(ModDataComponents.EXPRESSION.get(), 1);
                result = new ItemStack(BioForgeMod.STRAIN_STABLE.get());
                result.set(ModDataComponents.GENE_SLOTS.get(), genes);
                result.set(ModDataComponents.TRAITS.get(), genes.replace(',', '+'));
                result.set(ModDataComponents.EXPRESSION.get(), Math.min(3, expression + 1));
                result.set(ModDataComponents.CONTAMINATION.get(), 0);
                break;
            }
            default:
                return;
        }

        slots[SLOT_PRIMARY] = ItemStack.EMPTY;
        slots[SLOT_OUTPUT] = result;
        setChanged();
    }

    public void collect(Player player) {
        ItemStack stack = slots[SLOT_OUTPUT];
        if (!stack.isEmpty()) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            slots[SLOT_OUTPUT] = ItemStack.EMPTY;
            setChanged();
        }
    }

    // ---------- Container ----------

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : slots) {
            if (!stack.isEmpty()) return false;
        }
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
        if (current.isEmpty()) {
            setItem(slot, ItemStack.EMPTY);
        }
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
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots[i] = ItemStack.EMPTY;
        }
        progress = 0;
        setChanged();
    }

    // ---------- MenuProvider ----------

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        lastOperator = player.getUUID();
        return new GeneEditorMenu(containerId, playerInventory, this);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    // ---------- 持久化：直接保存 ItemStack，保留全部数据组件 ----------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!slots[i].isEmpty()) {
                tag.put("Slot" + i, slots[i].save(registries));
            }
        }
        tag.putInt("Progress", progress);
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
        lastOperator = tag.hasUUID("Operator") ? tag.getUUID("Operator") : null;
    }
}
