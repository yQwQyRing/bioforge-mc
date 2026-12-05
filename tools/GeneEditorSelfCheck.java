import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.InflaterInputStream;

import com.bioforge.GeneEditorLayout;
import com.bioforge.GeneTraitRules;

/**
 * 单方块质粒构建仪的布局自检：验证 3~5 个基因槽的解锁边界，
 * 以及 GUI 背景图确实是 176x166。CI 在编译模组前单独编译运行。
 */
public final class GeneEditorSelfCheck {
    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }

    public static void main(String[] args) throws Exception {
        int[][] cases = {
                {0, 3}, {1, 3}, {2, 3}, {3, 4}, {4, 5}, {5, 5}, {9, 5}
        };
        for (int[] c : cases) {
            int actual = GeneEditorLayout.visibleGeneSlots(c[0]);
            require(actual == c[1], "基因槽数量错误: filled=" + c[0]
                    + " expected=" + c[1] + " actual=" + actual);
        }
        require(GeneEditorLayout.GENE_SLOTS_MIN == 3, "最小基因槽不是 3");
        require(GeneEditorLayout.GENE_SLOTS_MAX == 5, "最大基因槽不是 5");
        System.out.println("GENE EDITOR LAYOUT OK: 3 -> 4 -> 5 slots");

        require(GeneTraitRules.options("minecraft:frog").contains(GeneTraitRules.JUMP),
                "青蛙必须能提供跳跃提升性状");
        require(GeneTraitRules.validTrait(GeneTraitRules.JUMP), "跳跃性状未注册");
        require(GeneTraitRules.options("minecraft:unknown_mob").size() >= 2,
                "未知生物也必须提供至少两个基因选项");
        for (String trait : GeneTraitRules.options("minecraft:blaze")) {
            require(!GeneTraitRules.label(trait).isEmpty(), "性状缺少中文标签: " + trait);
            require(GeneTraitRules.effectName(trait).startsWith("minecraft:"),
                    "性状缺少药水效果映射: " + trait);
        }
        System.out.println("GENE TRAITS OK: frog -> jump_boost, all traits labelled");

        if (args.length > 0) {
            byte[] png = Files.readAllBytes(Path.of(args[0]));
            require(png.length > 24, "GUI 背景图为空");
            require((png[0] & 0xFF) == 0x89 && png[1] == 'P' && png[2] == 'N' && png[3] == 'G',
                    "GUI 背景不是 PNG");
            int width = ((png[16] & 0xFF) << 24) | ((png[17] & 0xFF) << 16)
                    | ((png[18] & 0xFF) << 8) | (png[19] & 0xFF);
            int height = ((png[20] & 0xFF) << 24) | ((png[21] & 0xFF) << 16)
                    | ((png[22] & 0xFF) << 8) | (png[23] & 0xFF);
            require(width == 176 && height == 166,
                    "GUI 背景尺寸错误: " + width + "x" + height + "，期望 176x166");
            int colorType = png[25] & 0xFF;
            require(colorType == 6, "GUI 背景必须是 RGBA PNG，colorType=" + colorType);
            int[] panel = pixelAt(png, width, 10, 10);
            require(panel[0] == 198 && panel[1] == 198 && panel[2] == 198 && panel[3] == 255,
                    "GUI 背景配色不是原版灰阶 #c6c6c6: "
                            + panel[0] + "," + panel[1] + "," + panel[2] + "," + panel[3]);
            System.out.println("GUI BACKGROUND OK: " + width + "x" + height
                    + " vanilla-style #c6c6c6");
        }
    }

    /** 解压 IDAT 并读取面板内部像素，确认生成器没有回退到旧的彩色现代风背景。 */
    private static int[] pixelAt(byte[] png, int width, int x, int y) throws Exception {
        ByteArrayOutputStream idat = new ByteArrayOutputStream();
        int offset = 8;
        while (offset + 12 <= png.length) {
            int length = ((png[offset] & 0xFF) << 24) | ((png[offset + 1] & 0xFF) << 16)
                    | ((png[offset + 2] & 0xFF) << 8) | (png[offset + 3] & 0xFF);
            String tag = new String(png, offset + 4, 4, StandardCharsets.US_ASCII);
            if (tag.equals("IDAT")) {
                idat.write(png, offset + 8, length);
            }
            offset += 12 + length;
            if (tag.equals("IEND")) break;
        }
        byte[] raw;
        try (InflaterInputStream in = new InflaterInputStream(
                new ByteArrayInputStream(idat.toByteArray()))) {
            raw = in.readAllBytes();
        }
        int stride = 1 + width * 4;
        int index = y * stride + 1 + x * 4;
        require(raw.length > index + 3, "GUI 背景像素数据过短");
        require(raw[y * stride] == 0, "GUI 背景第 " + y + " 行 filter 应为 0");
        return new int[]{raw[index] & 0xFF, raw[index + 1] & 0xFF,
                raw[index + 2] & 0xFF, raw[index + 3] & 0xFF};
    }
}
