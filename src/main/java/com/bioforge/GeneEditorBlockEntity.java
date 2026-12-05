package com.bioforge;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * 阶段2 基因编辑器方块实体。
 *
 * <p>多方块结构（沉浸工程风格）：按 {@link MultiblockPatterns#GENE_EDITOR} 的 3D 图纸
 * 用钢架/玻璃/冷藏/铜管搭出生物安全柜，再用工程师锤右键主控制器激活。
 * 组装状态由 {@code assembled} 字段记录，未组装时不工作。
 * 工作模式由主输入槽物品自动判定：
 * <ul>
 *   <li>空质粒 → 重组：收集 1~3 个基因片段性状 + 限制酶，产出重组质粒</li>
 *   <li>重组质粒 → 转化：消耗培养物，按成功率产出工程菌株或失败培养物</li>
 *   <li>工程菌株 → 筛选：产出稳定菌株并提升表达强度</li>
 * </ul>
 * 性状通过 bioforge:gene_slots 数据组件一路传递到最终菌株。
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
    public static final int SLOT_REAGENT = 4;
    public static final int SLOT_OUTPUT = 5;
    public static final int SLOT_COUNT = 6;

    public final ItemStack[] slots = new ItemStack[SLOT_COUNT];
    public int progress = 0;
    /** 多方块是否已由工程师锤激活。 */
    private boolean assembled = false;

    public GeneEditorBlockEntity(BlockPos pos, BlockState state) {
        super(BioForgeMod.GENE_EDITOR_BE.get(), pos, state);
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots[i] = ItemStack.EMPTY;
        }
    }

    // ---------- 多方块结构 ----------

    /** 主控制器的水平朝向，来自放置时的方块状态。 */
    public Direction facing() {
        return getBlockState().getValue(GeneEditorBlock.FACING);
    }

    /** 当前 3D 图纸中不匹配（缺失或错误）的格数，0 表示可以组装。 */
    public int countInvalidBlocks() {
        if (level == null) return -1;
        return MultiblockPatterns.GENE_EDITOR.countInvalid(level, getBlockPos(), facing());
    }

    public boolean isAssembled() {
        return assembled;
    }

    public void setAssembled(boolean value) {
        this.assembled = value;
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = level.getBlockState(getBlockPos());
            // 方块状态驱动客户端模型切换：false=单格控制器，true=3×3×3 整体外壳
            if (state.getBlock() instanceof GeneEditorBlock
                    && state.getValue(GeneEditorBlock.ASSEMBLED) != value) {
                level.setBlock(getBlockPos(),
                        state.setValue(GeneEditorBlock.ASSEMBLED, value), 3);
            } else {
                level.sendBlockUpdated(getBlockPos(), state, state, 3);
            }
        }
    }

    /** 只有已组装且结构仍完整时才能工作；拆掉任一部件会自动停机。 */
    public boolean isStructureComplete() {
        return assembled && countInvalidBlocks() == 0;
    }

    // ---------- 模式与配方 ----------

    /** 根据主输入槽物品自动判定工作模式。 */
    public int mode() {
        ItemStack primary = slots[SLOT_PRIMARY];
        if (primary.isEmpty()) return MODE_NONE;
        if (primary.is(BioForgeMod.PLASMID_EMPTY.get())) return MODE_RECOMBINE;
        if (primary.is(BioForgeMod.RECOMBINANT_PLASMID.get())) return MODE_TRANSFORM;
        if (primary.is(BioForgeMod.STRAIN_ENGINEERED.get())) return MODE_SELECT;
        return MODE_NONE;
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

    /** GUI 槽位放行规则；试剂槽宽松放行，具体匹配在 canProcess 中判定。 */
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
                return geneTrait(stack) != null;
            case SLOT_REAGENT:
                return stack.is(BioForgeMod.RESTRICTION_ENZYME.get())
                        || stack.is(BioForgeMod.CULTURE.get());
            default:
                return false;
        }
    }

    private boolean canProcess() {
        if (!isStructureComplete()) return false;
        if (slots[SLOT_OUTPUT].isEmpty() == false) return false;
        int mode = mode();
        if (mode == MODE_NONE || processingTicks() <= 0) return false;
        if (mode == MODE_RECOMBINE) {
            if (!slots[SLOT_REAGENT].is(BioForgeMod.RESTRICTION_ENZYME.get())) return false;
            return collectGenes() != null;
        }
        if (mode == MODE_TRANSFORM) {
            return slots[SLOT_REAGENT].is(BioForgeMod.CULTURE.get());
        }
        // MODE_SELECT：只需要工程菌株，试剂槽可空
        return true;
    }

    public static void tick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
                            GeneEditorBlockEntity be) {
        // 结构被拆散时同步收起整体模型，避免留下孤立外壳
        if (be.assembled && MultiblockPatterns.GENE_EDITOR.countInvalid(level, pos, be.facing()) != 0) {
            be.setAssembled(false);
            return;
        }
        if (!be.canProcess()) return;
        be.progress++;
        if (be.progress >= be.processingTicks()) {
            be.finish();
            be.progress = 0;
            be.setChanged();
        }
    }

    /** 收集 1~3 号槽的基因片段性状，去重后以逗号拼接；无有效基因返回 null。 */
    private String collectGenes() {
        List<String> genes = new ArrayList<>();
        for (int i = SLOT_GENE1; i <= SLOT_GENE3; i++) {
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
                slots[SLOT_GENE1] = ItemStack.EMPTY;
                slots[SLOT_GENE2] = ItemStack.EMPTY;
                slots[SLOT_GENE3] = ItemStack.EMPTY;
                slots[SLOT_REAGENT] = ItemStack.EMPTY;
                break;
            }
            case MODE_TRANSFORM: {
                String genes = primary.getOrDefault(ModDataComponents.GENE_SLOTS.get(), "");
                int contamination = slots[SLOT_REAGENT]
                        .getOrDefault(ModDataComponents.CONTAMINATION.get(), 0);
                int chance = Math.max(20, 85 - geneCount(genes) * 5 - contamination / 10);
                if (level != null && level.getRandom().nextInt(100) < chance) {
                    result = new ItemStack(BioForgeMod.STRAIN_ENGINEERED.get());
                    result.set(ModDataComponents.GENE_SLOTS.get(), genes);
                    result.set(ModDataComponents.TRAITS.get(), genes.replace(',', '+'));
                    result.set(ModDataComponents.EXPRESSION.get(), 1);
                } else {
                    result = new ItemStack(BioForgeMod.FAILED_CULTURE.get());
                }
                slots[SLOT_REAGENT] = ItemStack.EMPTY;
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
        if (current.isEmpty() || amount <= 0) return ItemStack.EMPTY;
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
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots[i] = ItemStack.EMPTY;
        }
        progress = 0;
        setChanged();
    }

    // ---------- MenuProvider ----------

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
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
        tag.putBoolean("Assembled", assembled);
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
        assembled = tag.getBoolean("Assembled");
    }
}
