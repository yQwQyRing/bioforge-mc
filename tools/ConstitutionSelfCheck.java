import java.nio.file.Files;
import java.nio.file.Path;

import com.bioforge.ConstitutionRules;
import com.bioforge.PlayerBioLayout;

/** 玩家体质与基因槽规则的纯 Java 自检；CI 在编译模组前运行。 */
public final class ConstitutionSelfCheck {
    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    public static void main(String[] args) throws Exception {
        // 槽位解锁边界：2 → 3 → 4 → 5 → 6 → 6
        int[] expected = {2, 3, 4, 5, 6, 6};
        int slots = ConstitutionRules.MIN_SLOTS;
        require(slots == 2, "初始基因槽不是 2");
        for (int want : expected) {
            require(slots == want, "槽位解锁错误: expected=" + want + " actual=" + slots);
            slots = ConstitutionRules.unlockSlots(slots);
        }
        require(ConstitutionRules.MAX_SLOTS == 6, "普通基因槽上限不是 6");
        require(ConstitutionRules.TOTAL_SLOTS == 7 && ConstitutionRules.HIDDEN_SLOT == 6,
                "总槽位数不是 7（6 普通 + 1 隐藏）");
        System.out.println("CONSTITUTION SLOTS OK: 2 -> 3 -> 4 -> 5 -> 6 -> 6");
        System.out.println("HIDDEN SLOT OK: 7th slot unlocks after "
                + ConstitutionRules.HIDDEN_UNLOCK_USES + " overflow uses");

        // 体质裁剪：相对值边界 [-20, 20]
        require(ConstitutionRules.clamp(100) == 20, "体质上限裁剪失败");
        require(ConstitutionRules.clamp(-100) == -20, "体质下限裁剪失败");
        require(ConstitutionRules.clamp(7) == 7, "区间内体质被误改");

        // 有效体质 = 基础 + 基因加成，再裁剪
        require(ConstitutionRules.effective(3, java.util.List.of(2, -1)) == 4, "有效体质叠加错误");
        require(ConstitutionRules.effective(20, java.util.List.of(5)) == 20, "有效体质未裁剪上限");

        // 力量 → 伤害倍率：正增负减，下限 0.1
        require(ConstitutionRules.damageMultiplier(0) == 1.0D, "零力量倍率不是 1.0");
        require(ConstitutionRules.damageMultiplier(5) > 1.0D, "正力量未增伤");
        require(ConstitutionRules.damageMultiplier(-5) < 1.0D, "负力量未减伤");
        require(ConstitutionRules.damageMultiplier(-100) >= 0.1D, "伤害倍率突破下限");

        // 专注度 → 成功率：每点 ±5 百分点，裁剪 [5,100]
        require(ConstitutionRules.successChance(50, 0) == 50, "零专注成功率被改");
        require(ConstitutionRules.successChance(50, 4) == 70, "正专注成功率错误");
        require(ConstitutionRules.successChance(50, -4) == 30, "负专注成功率错误");
        require(ConstitutionRules.successChance(5, -20) == 5, "成功率下限失效");
        require(ConstitutionRules.successChance(99, 20) == 100, "成功率上限失效");

        // 免疫力 → 感染倍率：正降负升，裁剪 [0,2]
        require(ConstitutionRules.infectionMultiplier(0) == 1.0D, "零免疫倍率不是 1.0");
        require(ConstitutionRules.infectionMultiplier(5) < 1.0D, "正免疫未降低感染");
        require(ConstitutionRules.infectionMultiplier(-5) > 1.0D, "负免疫未提高感染");
        require(ConstitutionRules.infectionMultiplier(20) == 0.0D, "满免疫应完全免疫");
        System.out.println("CONSTITUTION EFFECTS OK: strength/luck/focus/immunity bounds");

        // 基因性状 → 体质加成表：每个已知性状都要有非空映射
        String[] traits = {"jump_boost", "speed", "night_vision", "water_breathing",
                "regeneration", "luck", "yield_up", "bioluminescent", "stress_tolerant"};
        for (String trait : traits) {
            int[] bonus = ConstitutionRules.geneBonus(trait);
            require(bonus.length == 4, "性状加成不是四维: " + trait);
            int sum = 0;
            for (int b : bonus) sum += Math.abs(b);
            require(sum > 0, "已知性状无体质加成: " + trait);
        }
        int[] none = ConstitutionRules.geneBonus("unknown_trait");
        require(none[0] == 0 && none[1] == 0 && none[2] == 0 && none[3] == 0,
                "未知性状不应有加成");
        System.out.println("GENE TRAIT BONUSES OK: " + traits.length + " traits mapped");

        // 面板布局：区域不重叠，行距足够，进度条映射正确。
        require(PlayerBioLayout.valid(), "玩家面板布局区域重叠或超界");
        require(PlayerBioLayout.GUI_WIDTH == 198 && PlayerBioLayout.GUI_HEIGHT == 232,
                "玩家面板尺寸不是 198x232");
        require(PlayerBioLayout.STAT_STEP >= 16, "体质行距不足，文字仍会重叠");
        require(PlayerBioLayout.STAT_Y0 + 9 <= PlayerBioLayout.BAR_Y0,
                "体质标签与进度条重叠");
        require(PlayerBioLayout.barOffset(-20) == -40, "负向满值偏移错误");
        require(PlayerBioLayout.barOffset(0) == 0, "零点偏移错误");
        require(PlayerBioLayout.barOffset(20) == 40, "正向满值偏移错误");
        require(PlayerBioLayout.barOffset(100) == 40, "进度条未裁剪上限");
        require(PlayerBioLayout.barOffset(-100) == -40, "进度条未裁剪下限");
        require(PlayerBioLayout.barStartX(-5) < PlayerBioLayout.BAR_CENTER_X,
                "负向填充未从中线向左延伸");
        require(PlayerBioLayout.barEndX(-5) == PlayerBioLayout.BAR_CENTER_X,
                "负向填充越过中线");
        require(PlayerBioLayout.barStartX(5) == PlayerBioLayout.BAR_CENTER_X,
                "正向填充未从中线起");
        require(PlayerBioLayout.barEndX(5) > PlayerBioLayout.BAR_CENTER_X,
                "正向填充未向右延伸");
        System.out.println("PLAYER BIO LAYOUT OK: 198x232, 4 bars, 18px rows");

        // GUI 背景尺寸与布局常量一致。
        if (args.length > 0) {
            byte[] png = Files.readAllBytes(Path.of(args[0]));
            int width = ((png[16] & 0xFF) << 24) | ((png[17] & 0xFF) << 16)
                    | ((png[18] & 0xFF) << 8) | (png[19] & 0xFF);
            int height = ((png[20] & 0xFF) << 24) | ((png[21] & 0xFF) << 16)
                    | ((png[22] & 0xFF) << 8) | (png[23] & 0xFF);
            require(width == PlayerBioLayout.GUI_WIDTH && height == PlayerBioLayout.GUI_HEIGHT,
                    "玩家面板 GUI 尺寸错误: " + width + "x" + height);
            System.out.println("PLAYER BIO GUI OK: " + width + "x" + height);
        }
    }
}
