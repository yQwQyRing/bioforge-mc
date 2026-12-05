package com.bioforge;

/**
 * 单方块基因编辑器的纯数据布局规则，不依赖 Minecraft API。
 *
 * <p>玩家放入质粒后，GUI 先显示 3 个基因插槽；插满第 3 个时解锁第 4 个，
 * 插满第 4 个时解锁第 5 个，最多 5 个。这样既保留「3~5 个插槽」的弹性，
 * 又不需要额外物品来扩容。CI 会单独编译本类并校验边界值。
 */
public final class GeneEditorLayout {
    public static final int GENE_SLOTS_MIN = 3;
    public static final int GENE_SLOTS_MAX = 5;

    private GeneEditorLayout() {
    }

    /** 已填入基因片段数 → 当前可见的基因插槽数。 */
    public static int visibleGeneSlots(int filledGenes) {
        if (filledGenes <= 0) {
            return GENE_SLOTS_MIN;
        }
        return Math.min(GENE_SLOTS_MAX, Math.max(GENE_SLOTS_MIN, filledGenes + 1));
    }
}
