package com.bioforge;

/** 召唤技能的阵营与仇恨策略（纯规则，便于 CI 自检）。 */
public final class SummonTargetRules {
    /** 召唤物主动搜索敌对生物的最大距离。 */
    public static final double HOSTILE_RANGE = 16.0D;
    /** 目标失效后重新索敌的间隔（游戏刻）。 */
    public static final int RETARGET_INTERVAL_TICKS = 10;
    /** 用于识别“由本 Mod 技能召唤”的实体标签。 */
    public static final String SUMMON_TAG = "bioforge_summon";
    /** 恼鬼把玩家（含施法者）视为友方，不再把玩家当作目标。 */
    public static final String ALLY_POLICY = "players_and_caster";
    /** 敌对生物判定使用原版 Enemy 标记接口。 */
    public static final String HOSTILE_POLICY = "minecraft:Enemy";

    private SummonTargetRules() {
    }

    public static boolean isSummonSkill(String skillId) {
        return "SUMMON_WOLF".equals(skillId)
                || "SUMMON_BEES".equals(skillId)
                || "SUMMON_VEX".equals(skillId);
    }

    /** 当前目标不存在或已死亡时需要重新索敌。 */
    public static boolean needsTarget(boolean hasTarget, boolean targetAlive) {
        return !hasTarget || !targetAlive;
    }
}
