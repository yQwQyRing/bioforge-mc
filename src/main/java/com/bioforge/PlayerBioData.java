package com.bioforge;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * 玩家生物档案：四维体质基础值 + 6 个基因片段插槽 + 已解锁槽数。
 *
 * <p>作为玩家附件数据（AttachmentType）持久化，死亡后保留。基因槽里放入的片段
 * 会按 {@link ConstitutionRules#geneBonus(String)} 叠加到有效体质上。
 */
public class PlayerBioData implements Container {
    public static final int GENE_SLOTS = 6;

    /** Codec 序列化：全部使用不可变字段构造，避免附件捕获 holder。 */
    public static final Codec<PlayerBioData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("strength").forGetter(d -> d.strength),
            Codec.INT.fieldOf("luck").forGetter(d -> d.luck),
            Codec.INT.fieldOf("focus").forGetter(d -> d.focus),
            Codec.INT.fieldOf("immunity").forGetter(d -> d.immunity),
            Codec.INT.fieldOf("unlocked").forGetter(d -> d.unlocked),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("genes").forGetter(d -> List.of(d.genes))
    ).apply(instance, PlayerBioData::new));

    private int strength;
    private int luck;
    private int focus;
    private int immunity;
    private int unlocked;
    private final ItemStack[] genes = new ItemStack[GENE_SLOTS];

    public PlayerBioData() {
        this(0, 0, 0, 0, ConstitutionRules.MIN_SLOTS, List.of());
    }

    private PlayerBioData(int strength, int luck, int focus, int immunity, int unlocked,
                          List<ItemStack> genes) {
        this.strength = ConstitutionRules.clamp(strength);
        this.luck = ConstitutionRules.clamp(luck);
        this.focus = ConstitutionRules.clamp(focus);
        this.immunity = ConstitutionRules.clamp(immunity);
        this.unlocked = Math.max(ConstitutionRules.MIN_SLOTS,
                Math.min(ConstitutionRules.MAX_SLOTS, unlocked));
        for (int i = 0; i < GENE_SLOTS; i++) {
            this.genes[i] = i < genes.size() && !genes.get(i).isEmpty()
                    ? genes.get(i).copy() : ItemStack.EMPTY;
        }
    }

    // ---------- 体质 ----------

    public int strength() { return strength; }
    public int luck() { return luck; }
    public int focus() { return focus; }
    public int immunity() { return immunity; }
    public int unlockedSlots() { return unlocked; }

    /** 直接调整基础体质（道具、事件使用），自动裁剪到边界。 */
    public void adjust(String stat, int delta) {
        int value = getRaw(stat) + delta;
        int clamped = ConstitutionRules.clamp(value);
        setRaw(stat, clamped);
    }

    public void setRaw(String stat, int value) {
        int clamped = ConstitutionRules.clamp(value);
        switch (stat) {
            case "strength" -> strength = clamped;
            case "luck" -> luck = clamped;
            case "focus" -> focus = clamped;
            case "immunity" -> immunity = clamped;
            default -> { }
        }
    }

    public int getRaw(String stat) {
        return switch (stat) {
            case "strength" -> strength;
            case "luck" -> luck;
            case "focus" -> focus;
            case "immunity" -> immunity;
            default -> 0;
        };
    }

    /** 汇总某一体质的「已装基因片段加成」。 */
    public int geneBonus(String stat) {
        int index = 0;
        for (int i = 0; i < ConstitutionRules.STAT_IDS.length; i++) {
            if (ConstitutionRules.STAT_IDS[i].equals(stat)) {
                index = i;
                break;
            }
        }
        int total = 0;
        for (int i = 0; i < unlocked; i++) {
            total += ConstitutionRules.geneBonus(geneTrait(genes[i]))[index];
        }
        return total;
    }

    /** 有效体质 = 基础 + 基因加成（裁剪到边界）。 */
    public int effective(String stat) {
        return ConstitutionRules.effective(getRaw(stat), List.of(geneBonus(stat)));
    }

    /** 已插入基因槽的性状 ID，供永久效果与基因负荷计算。 */
    public List<String> activeTraits() {
        List<String> traits = new ArrayList<>();
        for (int i = 0; i < unlocked; i++) {
            String trait = geneTrait(genes[i]);
            if (!trait.isEmpty()) traits.add(trait);
        }
        return traits;
    }

    /** 当前基因负荷：Boss 基因按 2 槽计。 */
    public int geneLoad() {
        return GeneEffectRules.load(activeTraits());
    }

    /** 指定槽位内的性状 ID（空槽或未解锁返回空串），供逐槽位按键释放技能。 */
    public String traitAt(int slot) {
        if (slot < 0 || slot >= unlocked || slot >= GENE_SLOTS) return "";
        return geneTrait(genes[slot]);
    }

    /** 解锁一个基因槽，返回是否成功（已达 6 槽返回 false）。 */
    public boolean unlockSlot() {
        if (unlocked >= ConstitutionRules.MAX_SLOTS) return false;
        unlocked = ConstitutionRules.unlockSlots(unlocked);
        return true;
    }

    private static String geneTrait(ItemStack stack) {
        if (stack.isEmpty()) return "";
        return stack.getOrDefault(ModDataComponents.GENE_TRAIT.get(), "");
    }

    // ---------- Container（基因槽） ----------

    @Override
    public int getContainerSize() {
        return GENE_SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : genes) {
            if (!stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < GENE_SLOTS ? genes[slot] : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= GENE_SLOTS || slot >= unlocked) return ItemStack.EMPTY;
        ItemStack current = genes[slot];
        if (current.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = current.split(amount);
        if (current.isEmpty()) genes[slot] = ItemStack.EMPTY;
        setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= GENE_SLOTS || slot >= unlocked) return ItemStack.EMPTY;
        ItemStack result = genes[slot];
        genes[slot] = ItemStack.EMPTY;
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= GENE_SLOTS || slot >= unlocked) return;
        genes[slot] = stack == null ? ItemStack.EMPTY : stack;
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void setChanged() {
        // 由 Menu 在完成写操作后调用 player.setData(...) 触发持久化与同步。
    }

    @Override
    public boolean stillValid(net.minecraft.world.entity.player.Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < GENE_SLOTS; i++) genes[i] = ItemStack.EMPTY;
        setChanged();
    }

    /** 导出给 Codec 的基因列表（固定 6 项，空槽用 EMPTY）。 */
    public List<ItemStack> geneList() {
        List<ItemStack> list = new ArrayList<>(GENE_SLOTS);
        for (ItemStack stack : genes) list.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        return list;
    }
}
