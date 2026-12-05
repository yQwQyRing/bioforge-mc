import java.nio.file.Files;
import java.nio.file.Path;

import com.bioforge.GeneEditorLayout;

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
            System.out.println("GUI BACKGROUND OK: " + width + "x" + height);
        }
    }
}
