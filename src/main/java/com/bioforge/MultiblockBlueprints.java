package com.bioforge;

import java.util.ArrayList;
import java.util.List;

/**
 * 多方块图纸的纯数据定义（不依赖 Minecraft API）。
 *
 * <p>独立出来是为了让 CI 能在没有模组依赖的情况下编译并自检图纸的行列数，
 * 避免再出现「静态初始化时图纸尺寸不符」这类编译期发现不了的崩溃。
 *
 * <p>图纸按 y(层) → z(行) → x(列) 展开：行数 = height × depth，每行 width 个字符。
 */
public final class MultiblockBlueprints {
    private MultiblockBlueprints() {
    }

    /** 阶段2 基因编辑器：3×3×3 生物安全柜，主控制器位于 (1,1,0)。 */
    public static String[] geneEditorRows() {
        return new String[]{
                // y=0 底座
                "FFF", "FCF", "FFF",
                // y=1 工作腔
                "FMG", "C*C", "GGG",
                // y=2 顶盖
                "FFF", "FPF", "FFF"
        };
    }

    /** 阶段3 发酵罐：5×5×5 工业发酵罐，主控制器位于 (2,2,0)。 */
    public static String[] bioreactorRows() {
        List<String> rows = new ArrayList<>();
        for (int y = 0; y < 5; y++) {
            for (int z = 0; z < 5; z++) {
                StringBuilder row = new StringBuilder();
                for (int x = 0; x < 5; x++) {
                    char c;
                    boolean edgeX = x == 0 || x == 4;
                    boolean edgeZ = z == 0 || z == 4;
                    if (y == 0) {
                        c = 'F';
                    } else if (y == 4) {
                        c = (edgeX && edgeZ) ? 'F' : (x == 2 && z == 2 ? 'P' : 'F');
                    } else if (edgeX && edgeZ) {
                        c = 'F';
                    } else if (z == 0 && x == 2 && y == 2) {
                        c = 'M';
                    } else if (z == 0) {
                        c = (x == 1 || x == 3) ? 'G' : 'F';
                    } else if (edgeX || edgeZ) {
                        c = (x == 2 || z == 2) ? 'G' : 'F';
                    } else {
                        c = '*';
                    }
                    row.append(c);
                }
                rows.add(row.toString());
            }
        }
        return rows.toArray(new String[0]);
    }
}
