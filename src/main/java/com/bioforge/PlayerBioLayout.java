package com.bioforge;

/**
 * 玩家面板的纯布局规则：GUI 尺寸、槽位坐标、体质进度条几何。
 *
 * <p>不依赖 Minecraft API，供 Menu、Screen 与 CI 自检共用，避免服务端槽位坐标
 * 与客户端绘制坐标漂移。体质条以 0 为中心：正值向右填充绿色，负值向左填充红色。
 */
public final class PlayerBioLayout {
    private PlayerBioLayout() {
    }

    public static final int GUI_WIDTH = 198;
    public static final int GUI_HEIGHT = 232;

    /** 7 个基因槽（6 普通 + 1 隐藏），横向间距 20 像素。 */
    public static final int GENE_COUNT = ConstitutionRules.TOTAL_SLOTS;
    public static final int GENE_X0 = 18;
    public static final int GENE_STEP = 20;
    public static final int GENE_Y = 30;
    public static final int GENE_LABEL_Y = 20;

    /** 体质区：标签与进度条分成两行，行距 18 像素，杜绝文字重叠。 */
    public static final int STAT_COUNT = 4;
    public static final int STAT_LABEL_X = 12;
    public static final int STAT_Y0 = 58;
    public static final int STAT_STEP = 18;
    public static final int VALUE_X = 166;

    public static final int BAR_X = 62;
    public static final int BAR_Y0 = 68;
    public static final int BAR_WIDTH = 96;
    public static final int BAR_HEIGHT = 9;
    public static final int BAR_CENTER_X = BAR_X + BAR_WIDTH / 2;
    public static final int BAR_PER_POINT = 2;
    public static final int BAR_MAX_OFFSET = ConstitutionRules.MAX_CONSTITUTION * BAR_PER_POINT;

    /** 玩家背包与快捷栏，水平居中于 198 像素宽面板。 */
    public static final int INV_X0 = 18;
    public static final int INV_Y0 = 146;
    public static final int INV_STEP = 18;
    public static final int INV_LABEL_Y = 136;
    public static final int HOTBAR_Y = 204;

    /** 基因槽左上角对应的按键数字标签位置（画在槽上方）。 */
    public static final int GENE_KEY_LABEL_Y = 8;

    public static int geneX(int index) {
        return GENE_X0 + index * GENE_STEP;
    }

    public static int statLabelY(int index) {
        return STAT_Y0 + index * STAT_STEP;
    }

    public static int barY(int index) {
        return BAR_Y0 + index * STAT_STEP;
    }

    /** 体质值 → 相对中线的像素偏移，先裁剪到 [-20,20] 再换算。 */
    public static int barOffset(int value) {
        int clamped = ConstitutionRules.clamp(value);
        return clamped * BAR_PER_POINT;
    }

    public static int barStartX(int value) {
        int offset = barOffset(value);
        return offset >= 0 ? BAR_CENTER_X : BAR_CENTER_X + offset;
    }

    public static int barEndX(int value) {
        int offset = barOffset(value);
        return offset >= 0 ? BAR_CENTER_X + offset : BAR_CENTER_X;
    }

    /** 布局自洽性：各区域不重叠，进度条不会被两侧文字压住。 */
    public static boolean valid() {
        int lastBarBottom = barY(STAT_COUNT - 1) + BAR_HEIGHT;
        return GENE_Y + 17 < STAT_Y0
                && STAT_LABEL_X + 30 <= BAR_X
                && BAR_X + BAR_WIDTH + 4 <= VALUE_X
                && lastBarBottom < INV_LABEL_Y
                && HOTBAR_Y + 17 + 8 < GUI_HEIGHT
                && BAR_MAX_OFFSET * 2 <= BAR_WIDTH;
    }
}
