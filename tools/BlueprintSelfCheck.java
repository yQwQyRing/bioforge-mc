import com.bioforge.MultiblockBlueprints;

/**
 * 图纸自检：验证行列数与主控制器字符位置。
 * CI 在编译模组前先编译本文件与 MultiblockBlueprints.java 并运行，
 * 能在没有 Minecraft 依赖的情况下抓出图纸尺寸错误。
 */
public final class BlueprintSelfCheck {
    private static void check(String[] rows, int width, int height, int depth,
                              int controllerY, int controllerZ, int controllerX, String name) {
        if (rows == null || rows.length != height * depth) {
            throw new IllegalStateException(name + ": 图纸行数 " + (rows == null ? "null" : rows.length)
                    + "，期望 " + (height * depth));
        }
        for (int i = 0; i < rows.length; i++) {
            if (rows[i] == null || rows[i].length() != width) {
                throw new IllegalStateException(name + ": 第 " + i + " 行宽度错误: " + rows[i]);
            }
        }
        char controller = rows[controllerY * depth + controllerZ].charAt(controllerX);
        if (controller != 'M') {
            throw new IllegalStateException(name + ": 控制器位置 (" + controllerX + "," + controllerY
                    + "," + controllerZ + ") 是 '" + controller + "'，期望 'M'");
        }
        System.out.println(name + " OK: " + rows.length + " rows x " + width + " chars, controller=M");
    }

    public static void main(String[] args) {
        check(MultiblockBlueprints.geneEditorRows(), 3, 3, 3, 1, 0, 1, "GENE_EDITOR");
        check(MultiblockBlueprints.bioreactorRows(), 5, 5, 5, 2, 0, 2, "BIOREACTOR");
        System.out.println("ALL BLUEPRINTS PASS");
    }
}
