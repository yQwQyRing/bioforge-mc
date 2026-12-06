package com.bioforge;

import java.util.List;

/**
 * 玩家体质与基因槽的纯规则类，不依赖 Minecraft，供 CI 自检与游戏逻辑共用。
 *
 * <p>体质是相对值：初始 0，可正可负。正值给予对应增益，负值给予反向效果：
 * <ul>
 *   <li>力量：正值提升近战伤害，负值降低；</li>
 *   <li>幸运：正值提升战利品/钓鱼好物概率，负值降低；</li>
 *   <li>专注度：正值提升生物工程操作成功率，负值降低；</li>
 *   <li>免疫力：正值降低被感染概率，负值提高。</li>
 * </ul>
 *
 * <p>槽位分两部分：普通槽由潜力开放药逐级解锁（2→3→4→5→6，封顶 {@link #MAX_SLOTS}）；
 * 第 7 槽是隐藏槽（索引 {@link #HIDDEN_SLOT}），只在普通槽满后继续使用潜力开放药
 * {@link #HIDDEN_UNLOCK_USES} 次才解锁。第 7 槽一旦放入基因片段即触发基因负荷（排异反应）。
 */
public final class ConstitutionRules {
    private ConstitutionRules() {
    }

    public static final int MIN_SLOTS = 2;
    /** 普通槽上限：潜力开放药最高只能开到第 6 槽。 */
    public static final int MAX_SLOTS = 6;
    /** 隐藏槽索引（第 7 槽），需满槽后额外使用潜力开放药若干次才解锁。 */
    public static final int HIDDEN_SLOT = 6;
    /** 隐藏槽在数组中的下标，与 HIDDEN_SLOT 同义，供容器与展示统一引用。 */
    public static final int HIDDEN_SLOT_INDEX = HIDDEN_SLOT;
    /** 槽位总数：6 普通槽 + 1 隐藏槽。 */
    public static final int TOTAL_SLOTS = 7;
    /** 满槽后继续使用潜力开放药达此次数时解锁隐藏槽。 */
    public static final int HIDDEN_UNLOCK_USES = 10;
    public static final int MAX_CONSTITUTION = 20;

    /**
     * 旧的基因负荷阈值已废弃：负荷现在只由第 7 隐藏槽是否放入基因片段决定。
     * 保留常量仅为兼容读取旧文案，不再参与伤害判定。
     */
    @Deprecated
    public static final int GENE_LOAD_LIMIT = 4;

    /** 槽位数量边界：初始 2，解锁道具逐次 +1，封顶 6（隐藏槽不在此列）。 */
    public static int unlockSlots(int current) {
        return Math.min(MAX_SLOTS, current + 1);
    }

    /** 满槽后累计使用次数是否已达解锁隐藏槽的门槛。 */
    public static boolean reachesHiddenUnlock(int overflowUses) {
        return overflowUses >= HIDDEN_UNLOCK_USES;
    }

    /** 满槽后的计数展示用：距离解锁隐藏槽还剩几次。 */
    public static int usesUntilHidden(int overflowUses) {
        return Math.max(0, HIDDEN_UNLOCK_USES - overflowUses);
    }

    /** 槽位索引是否合法（含隐藏槽，0~6）。 */
    public static boolean validSlot(int slot) {
        return slot >= 0 && slot < TOTAL_SLOTS;
    }

    /** 槽位是否可用：普通槽看已解锁数，隐藏槽看 hiddenUnlocked。 */
    public static boolean slotUsable(int slot, int unlocked, boolean hiddenUnlocked) {
        if (!validSlot(slot)) return false;
        if (slot == HIDDEN_SLOT) return hiddenUnlocked;
        return slot < unlocked;
    }

    /** 体质调整后的边界：[-20, 20]，防止单次道具把数值堆到失衡。 */
    public static int clamp(int value) {
        return Math.max(-MAX_CONSTITUTION, Math.min(MAX_CONSTITUTION, value));
    }

    /** 有效体质 = 基础值 + 已装基因片段的加成，再裁剪到边界。 */
    public static int effective(int base, List<Integer> geneBonuses) {
        int total = base;
        if (geneBonuses != null) {
            for (Integer bonus : geneBonuses) {
                if (bonus != null) total += bonus;
            }
        }
        return clamp(total);
    }

    /**
     * 力量 → 近战伤害倍率。每点力量 ±10%，下限 0.1 倍避免负值把伤害变成负数。
     */
    public static double damageMultiplier(int strength) {
        return Math.max(0.1D, 1.0D + strength * 0.10D);
    }

    /**
     * 幸运 → 原版 luck 属性值（直接映射到 Attributes.LUCK）。
     */
    public static double luckAttribute(int luck) {
        return luck;
    }

    /**
     * 专注度 → 操作成功率修正（百分点）。每点专注 ±5 个百分点。
     * 结果裁剪到 [5, 100]，保证任何体质下都不会出现必失败或突破 100%。
     */
    public static int successChance(int baseChance, int focus) {
        int chance = baseChance + focus * 5;
        return Math.max(5, Math.min(100, chance));
    }

    /**
     * 免疫力 → 感染概率倍率。每点免疫 ±10%，下限 0（满免疫完全不感染），
     * 上限 2.0（极负免疫最多翻倍概率，避免数值失控）。
     */
    public static double infectionMultiplier(int immunity) {
        return Math.max(0.0D, Math.min(2.0D, 1.0D - immunity * 0.10D));
    }

    /**
     * 基因负荷 → 受到伤害倍率。负荷只由第 7 隐藏槽是否放入基因片段决定：
     * 隐藏槽一旦装载片段即触发排异反应，受到伤害翻倍；前 6 槽装多少都不再触发。
     */
    public static double damageTakenMultiplier(boolean hiddenSlotFilled) {
        return hiddenSlotFilled ? 2.0D : 1.0D;
    }

    /** 体质 ID → 中文显示名键后缀，供自检固定枚举。 */
    public static final String[] STAT_IDS = {"strength", "luck", "focus", "immunity"};

    /** 基因性状 → 四维体质加成，按顺序对应 STAT_IDS。 */
    public static int[] geneBonus(String trait) {
        if (trait == null || trait.isEmpty()) return new int[4];
        return switch (trait) {
            // 提取器产出的生物性状
            case "jump_boost" -> new int[]{2, 0, 0, 0};
            case "speed" -> new int[]{1, 0, 1, 0};
            case "night_vision" -> new int[]{0, 0, 1, 0};
            case "water_breathing" -> new int[]{0, 0, 0, 1};
            case "regeneration" -> new int[]{0, 0, 0, 2};
            case "luck" -> new int[]{0, 2, 0, 0};
            // 旧灰模性状
            case "yield_up" -> new int[]{0, 0, 1, 0};
            case "bioluminescent" -> new int[]{0, 1, 0, 0};
            case "stress_tolerant" -> new int[]{0, 0, 0, 1};
            default -> new int[4];
        };
    }
}
