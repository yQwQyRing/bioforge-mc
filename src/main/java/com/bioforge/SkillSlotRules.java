package com.bioforge;

/**
 * 技能槽位按键规则（纯 Java，不依赖 Minecraft）。
 *
 * <p>每个基因槽位对应一个独立按键：槽位 N 的按键只释放槽位 N 里的那个主动技能。
 * 这样玩家可以同时装备多个主动技能并分别触发，也解决了「末影瞬移排在后面永远轮不到」的问题。
 * 默认键位为数字键 1~6，与原版一致使用 GLFW keycode（KEY_1 = 49）。
 */
public final class SkillSlotRules {
    public static final int SLOT_COUNT = 6;
    public static final int KEY_1_BASE = 49;

    private SkillSlotRules() {
    }

    /** 槽位索引是否合法（0~5）。 */
    public static boolean validSlot(int slot) {
        return slot >= 0 && slot < SLOT_COUNT;
    }

    /** 默认键位 GLFW keycode：数字键 1~6。 */
    public static int defaultKey(int slot) {
        return validSlot(slot) ? KEY_1_BASE + slot : -1;
    }

    /** 语言键：key.bioforge.slot.1 ... slot.6。 */
    public static String keyName(int slot) {
        return "key.bioforge.slot." + (slot + 1);
    }
}
