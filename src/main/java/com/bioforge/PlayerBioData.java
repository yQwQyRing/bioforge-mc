package com.bioforge;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * 玩家生物档案：四维体质基础值 + 7 个基因片段插槽（6 普通 + 1 隐藏）+ 已解锁槽数。
 *
 * <p>作为玩家附件数据（AttachmentType）持久化，死亡后保留。基因槽里放入的片段
 * 会按 {@link ConstitutionRules#geneBonus(String)} 叠加到有效体质上。
 *
 * <p>槽位 3~6 由潜力开放药逐级解锁；第 7 槽是隐藏槽，满槽后再用潜力开放药
 * {@link ConstitutionRules#HIDDEN_UNLOCK_USES} 次才解锁。隐藏槽一旦装了基因片段，
 * 即触发基因负荷（排异反应：受到伤害翻倍）。
 */
public class PlayerBioData implements Container {
    /** 容器槽位总数：6 普通槽 + 1 隐藏槽。 */
    public static final int GENE_SLOTS = ConstitutionRules.TOTAL_SLOTS;

    /** 潜力开放药的一次使用结果。 */
    public enum UnlockerResult {
        /** 普通槽 +1。 */
        UNLOCKED,
        /** 已满 6 槽，本次仅累计计数（道具仍消耗）。 */
        OVERFLOW,
        /** 本次累计达到门槛，隐藏槽解锁。 */
        HIDDEN_UNLOCKED,
        /** 隐藏槽也已解锁，仍是满槽状态（道具仍消耗）。 */
        MAXED
    }

    /** Codec 序列化：新增字段用 optionalFieldOf 兼容旧存档。 */
    public static final Codec<PlayerBioData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("strength").forGetter(d -> d.strength),
            Codec.INT.fieldOf("luck").forGetter(d -> d.luck),
            Codec.INT.fieldOf("focus").forGetter(d -> d.focus),
            Codec.INT.fieldOf("immunity").forGetter(d -> d.immunity),
            Codec.INT.fieldOf("unlocked").forGetter(d -> d.unlocked),
            Codec.INT.optionalFieldOf("overflow_uses", 0).forGetter(d -> d.overflowUses),
            Codec.BOOL.optionalFieldOf("hidden_unlocked", false).forGetter(d -> d.hiddenUnlocked),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("genes").forGetter(d -> List.of(d.genes))
    ).apply(instance, PlayerBioData::new));

    private int strength;
    private int luck;
    private int focus;
    private int immunity;
    private int unlocked;
    /** 满 6 槽后继续使用潜力开放药的次数，达到 10 次解锁隐藏槽。 */
    private int overflowUses;
    /** 隐藏槽是否已解锁。 */
    private boolean hiddenUnlocked;
    private final ItemStack[] genes = new ItemStack[GENE_SLOTS];

    public PlayerBioData() {
        this(0, 0, 0, 0, ConstitutionRules.MIN_SLOTS, 0, false, List.of());
    }

    private PlayerBioData(int strength, int luck, int focus, int immunity, int unlocked,
                          int overflowUses, boolean hiddenUnlocked, List<ItemStack> genes) {
        this.strength = ConstitutionRules.clamp(strength);
        this.luck = ConstitutionRules.clamp(luck);
        this.focus = ConstitutionRules.clamp(focus);
        this.immunity = ConstitutionRules.clamp(immunity);
        this.unlocked = Math.max(ConstitutionRules.MIN_SLOTS,
                Math.min(ConstitutionRules.MAX_SLOTS, unlocked));
        this.overflowUses = Math.max(0, overflowUses);
        this.hiddenUnlocked = hiddenUnlocked;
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
    public int overflowUses() { return overflowUses; }
    public boolean hiddenUnlocked() { return hiddenUnlocked; }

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
        for (int i = 0; i < GENE_SLOTS; i++) {
            if (!slotUsable(i)) continue;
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
        for (int i = 0; i < GENE_SLOTS; i++) {
            if (!slotUsable(i)) continue;
            String trait = geneTrait(genes[i]);
            if (!trait.isEmpty()) traits.add(trait);
        }
        return traits;
    }

    /** 当前基因负荷（展示用）：Boss 基因按 2 槽计。是否触发排异另看 {@link #hiddenSlotFilled()}。 */
    public int geneLoad() {
        return GeneEffectRules.load(activeTraits());
    }

    /** 第 7 隐藏槽是否装了基因片段——这是现在唯一触发基因负荷（排异）的条件。 */
    public boolean hiddenSlotFilled() {
        return hiddenUnlocked && !genes[ConstitutionRules.HIDDEN_SLOT].isEmpty();
    }

    /** 指定槽位内的性状 ID（槽位不可用或空槽返回空串），供逐槽位按键释放技能。 */
    public String traitAt(int slot) {
        if (!slotUsable(slot)) return "";
        return geneTrait(genes[slot]);
    }

    /** 槽位当前是否可用：普通槽看已解锁数，隐藏槽看隐藏解锁标记。 */
    public boolean slotUsable(int slot) {
        return ConstitutionRules.slotUsable(slot, unlocked, hiddenUnlocked);
    }

    /** 使用一个潜力开放药：普通槽未满则 +1；满槽后计数，满 10 次解锁隐藏槽。 */
    public UnlockerResult useUnlocker() {
        if (unlocked < ConstitutionRules.MAX_SLOTS) {
            unlocked = ConstitutionRules.unlockSlots(unlocked);
            return UnlockerResult.UNLOCKED;
        }
        if (hiddenUnlocked) {
            // 已达全部上限：按玩家要求道具仍消耗，只是不再产生新槽位。
            return UnlockerResult.MAXED;
        }
        overflowUses = Math.min(ConstitutionRules.HIDDEN_UNLOCK_USES, overflowUses + 1);
        if (ConstitutionRules.reachesHiddenUnlock(overflowUses)) {
            hiddenUnlocked = true;
            return UnlockerResult.HIDDEN_UNLOCKED;
        }
        return UnlockerResult.OVERFLOW;
    }

    /** 解锁一个普通基因槽，返回是否成功（已达 6 槽返回 false）。 */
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

    /**
     * 容器写操作只校验物理边界，不按 unlocked 拦截。
     *
     * <p>这是槽位 3~6 放基因不显示的修复关键：客户端容器同步会调用本方法写入服务端下发的
     * 槽位物品，而客户端重建的 data 里 unlocked 仍是初始值 2；旧版在此处用 `slot >= unlocked`
     * 拦截，直接把槽位 3~6 的同步数据丢弃，导致 GUI 空白。是否可放/可取由 Menu 的
     * GeneSlot.mayPlace / mayPickup 依据 DataSlot 同步后的 unlocked 判定。
     */
    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= GENE_SLOTS) return ItemStack.EMPTY;
        ItemStack current = genes[slot];
        if (current.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = current.split(amount);
        if (current.isEmpty()) genes[slot] = ItemStack.EMPTY;
        setChanged();
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= GENE_SLOTS) return ItemStack.EMPTY;
        ItemStack result = genes[slot];
        genes[slot] = ItemStack.EMPTY;
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= GENE_SLOTS) return;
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

    /** 导出给 Codec 的基因列表（固定 7 项，空槽用 EMPTY）。 */
    public List<ItemStack> geneList() {
        List<ItemStack> list = new ArrayList<>(GENE_SLOTS);
        for (ItemStack stack : genes) list.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        return list;
    }
}
